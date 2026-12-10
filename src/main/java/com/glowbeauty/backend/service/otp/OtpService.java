package com.glowbeauty.backend.service.otp;

import com.glowbeauty.backend.entity.EmailOtp;
import com.glowbeauty.backend.exception.ApiException;
import com.glowbeauty.backend.repository.EmailOtpRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

/**
 * Cryptographically random 6-digit OTP generator & verifier with
 * expiration, resend cooldown, and failed-attempt throttling.
 */
@Service
public class OtpService {

    public static final String PURPOSE_ACCOUNT_VERIFICATION = "ACCOUNT_VERIFICATION";
    public static final String PURPOSE_LOGIN_OTP = "LOGIN_OTP";
    public static final String PURPOSE_ORDER_CONFIRMATION = "ORDER_CONFIRMATION";

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final EmailOtpRepository otpRepository;
    private final int expirationMinutes;
    private final int resendCooldownSeconds;
    private final int maxAttempts;

    public OtpService(
        EmailOtpRepository otpRepository,
        @Value("${app.otp.expiration-minutes:10}") int expirationMinutes,
        @Value("${app.otp.resend-cooldown-seconds:60}") int resendCooldownSeconds,
        @Value("${app.otp.max-attempts:5}") int maxAttempts
    ) {
        this.otpRepository = otpRepository;
        this.expirationMinutes = expirationMinutes;
        this.resendCooldownSeconds = resendCooldownSeconds;
        this.maxAttempts = maxAttempts;
    }

    public int getExpirationMinutes() {
        return expirationMinutes;
    }

    public int getResendCooldownSeconds() {
        return resendCooldownSeconds;
    }

    @Transactional
    public String issueOtp(String email, String purpose, String referenceId, boolean enforceCooldown) {
        String normalizedEmail = email.trim().toLowerCase();
        Instant now = Instant.now();

        if (enforceCooldown) {
            Optional<EmailOtp> latestOpt = (referenceId == null)
                ? otpRepository.findTopByEmailIgnoreCaseAndPurposeAndConsumedFalseOrderByCreatedAtDesc(normalizedEmail, purpose)
                : otpRepository.findTopByEmailIgnoreCaseAndPurposeAndReferenceIdAndConsumedFalseOrderByCreatedAtDesc(
                    normalizedEmail, purpose, referenceId
                );

            if (latestOpt.isPresent()) {
                EmailOtp latest = latestOpt.get();
                long elapsed = Duration.between(latest.getLastSentAt(), now).getSeconds();
                if (elapsed < resendCooldownSeconds) {
                    long remaining = resendCooldownSeconds - elapsed;
                    throw new ApiException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Please wait " + remaining + " second(s) before requesting another OTP."
                    );
                }
            }
        }

        List<EmailOtp> previousList = otpRepository.findByEmailIgnoreCaseAndPurposeAndConsumedFalse(normalizedEmail, purpose);
        for (EmailOtp prev : previousList) {
            if (referenceId == null || referenceId.equals(prev.getReferenceId())) {
                prev.setConsumed(true);
                otpRepository.save(prev);
            }
        }

        String rawOtp = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));

        EmailOtp entity = new EmailOtp();
        entity.setEmail(normalizedEmail);
        entity.setPurpose(purpose);
        entity.setReferenceId(referenceId);
        entity.setOtpHash(hashOtp(normalizedEmail, purpose, rawOtp));
        entity.setExpiresAt(now.plus(Duration.ofMinutes(expirationMinutes)));
        entity.setAttempts(0);
        entity.setMaxAttempts(maxAttempts);
        entity.setLastSentAt(now);
        entity.setConsumed(false);
        otpRepository.save(entity);

        return rawOtp;
    }

    @Transactional(noRollbackFor = ApiException.class)
    public void verifyOtp(String email, String purpose, String referenceId, String submittedOtp) {
        String normalizedEmail = email.trim().toLowerCase();
        Optional<EmailOtp> otpOpt = (referenceId == null)
            ? otpRepository.findTopByEmailIgnoreCaseAndPurposeAndConsumedFalseOrderByCreatedAtDesc(normalizedEmail, purpose)
            : otpRepository.findTopByEmailIgnoreCaseAndPurposeAndReferenceIdAndConsumedFalseOrderByCreatedAtDesc(
                normalizedEmail, purpose, referenceId
            );

        EmailOtp otpEntity = otpOpt.orElseThrow(() ->
            new ApiException(HttpStatus.BAD_REQUEST, "No active OTP found. Please request a new OTP.")
        );

        if (Instant.now().isAfter(otpEntity.getExpiresAt())) {
            otpEntity.setConsumed(true);
            otpRepository.save(otpEntity);
            throw new ApiException(HttpStatus.BAD_REQUEST, "OTP has expired. Please request a new one.");
        }

        if (otpEntity.getAttempts() >= otpEntity.getMaxAttempts()) {
            otpEntity.setConsumed(true);
            otpRepository.save(otpEntity);
            throw new ApiException(
                HttpStatus.TOO_MANY_REQUESTS,
                "Maximum OTP attempts exceeded. Please request a new OTP."
            );
        }

        String submittedHash = hashOtp(normalizedEmail, purpose, submittedOtp.trim());
        boolean matches = MessageDigest.isEqual(
            submittedHash.getBytes(StandardCharsets.UTF_8),
            otpEntity.getOtpHash().getBytes(StandardCharsets.UTF_8)
        );

        if (!matches) {
            int nextAttempts = otpEntity.getAttempts() + 1;
            otpEntity.setAttempts(nextAttempts);
            if (nextAttempts >= otpEntity.getMaxAttempts()) {
                otpEntity.setConsumed(true);
                otpRepository.save(otpEntity);
                throw new ApiException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Incorrect OTP. Maximum attempts reached; please request a new OTP."
                );
            }
            otpRepository.save(otpEntity);
            int remaining = otpEntity.getMaxAttempts() - nextAttempts;
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Invalid OTP. " + remaining + " attempt(s) remaining."
            );
        }

        otpEntity.setConsumed(true);
        otpRepository.save(otpEntity);
    }

    private String hashOtp(String email, String purpose, String rawOtp) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest((email + "|" + purpose + "|" + rawOtp).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to hash OTP", ex);
        }
    }
}
