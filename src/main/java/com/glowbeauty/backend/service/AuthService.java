package com.glowbeauty.backend.service;

import com.glowbeauty.backend.dto.AuthDtos.*;
import com.glowbeauty.backend.entity.PasswordResetToken;
import com.glowbeauty.backend.entity.User;
import com.glowbeauty.backend.exception.ApiException;
import com.glowbeauty.backend.repository.PasswordResetTokenRepository;
import com.glowbeauty.backend.repository.UserRepository;
import com.glowbeauty.backend.security.TokenService;
import com.glowbeauty.backend.service.email.EmailService;
import com.glowbeauty.backend.service.email.EmailTemplateService;
import com.glowbeauty.backend.service.otp.OtpService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

/**
 * Handles customer registration with email OTP verification, login,
 * separate administrator login, and single-use forgot/reset password links.
 */
@Service
public class AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final OtpService otpService;
    private final EmailService emailService;
    private final EmailTemplateService emailTemplateService;
    private final String resetSecret;
    private final int resetExpirationMinutes;
    private final String frontendUrl;

    public AuthService(
        UserRepository userRepository,
        PasswordResetTokenRepository resetTokenRepository,
        PasswordEncoder passwordEncoder,
        TokenService tokenService,
        OtpService otpService,
        EmailService emailService,
        EmailTemplateService emailTemplateService,
        @Value("${app.reset.secret}") String resetSecret,
        @Value("${app.reset.expiration-minutes:15}") int resetExpirationMinutes,
        @Value("${app.frontend.url:http://localhost:5500/index.html}") String frontendUrl
    ) {
        this.userRepository = userRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.otpService = otpService;
        this.emailService = emailService;
        this.emailTemplateService = emailTemplateService;
        this.resetSecret = resetSecret;
        this.resetExpirationMinutes = resetExpirationMinutes;
        this.frontendUrl = frontendUrl;
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        if (!request.password().equals(request.confirmPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password and confirm password do not match.");
        }

        String normalizedEmail = request.email().trim().toLowerCase();
        String normalizedPhone = normalizeIndianPhone(request.phone());

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);
        if (user != null) {
            if (user.isEmailVerified()) {
                throw new ApiException(HttpStatus.CONFLICT, "An account with this email is already registered.");
            }
            user.setFullName(request.fullName().trim());
            user.setPhone(normalizedPhone);
            user.setPasswordHash(passwordEncoder.encode(request.password()));
            user.setRole("CUSTOMER");
            user.setActive(true);
        } else {
            user = new User(
                request.fullName().trim(),
                normalizedEmail,
                normalizedPhone,
                passwordEncoder.encode(request.password()),
                "CUSTOMER"
            );
            user.setEmailVerified(false);
            user.setActive(true);
        }

        User saved = userRepository.save(user);
        String otp = otpService.issueOtp(
            saved.getEmail(),
            OtpService.PURPOSE_ACCOUNT_VERIFICATION,
            null,
            false
        );

        String html = emailTemplateService.buildAccountVerificationOtpEmail(
            saved.getFullName(),
            otp,
            otpService.getExpirationMinutes()
        );
        boolean sent = emailService.sendHtmlEmail(
            saved.getEmail(),
            "Verify your Glow Beauty Store account (OTP)",
            html
        );

        String msg = sent
            ? "Registration successful! We sent a 6-digit verification OTP to " + saved.getEmail() + "."
            : "Account created for " + saved.getEmail() + ". Configure SMTP credentials in .env to deliver verification OTP emails.";

        return new RegisterResponse(true, saved.getEmail(), otpService.getResendCooldownSeconds(), msg);
    }

    @Transactional
    public AuthResponse verifyRegistrationOtp(VerifyOtpRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Account not found for this email."));

        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This account has been deactivated by an administrator.");
        }

        otpService.verifyOtp(normalizedEmail, OtpService.PURPOSE_ACCOUNT_VERIFICATION, null, request.otp());

        user.setEmailVerified(true);
        user.setVerifiedAt(Instant.now());
        User saved = userRepository.save(user);

        String token = tokenService.generateToken(saved);
        return new AuthResponse(
            token,
            toProfile(saved),
            "Email verified! Welcome to Glow Beauty Store, " + saved.getFullName() + "!"
        );
    }

    @Transactional
    public OtpStatusResponse resendRegistrationOtp(ResendOtpRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Account not found for this email."));

        if (user.isEmailVerified()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Your email is already verified. Please log in.");
        }

        String otp = otpService.issueOtp(
            normalizedEmail,
            OtpService.PURPOSE_ACCOUNT_VERIFICATION,
            null,
            true
        );

        String html = emailTemplateService.buildAccountVerificationOtpEmail(
            user.getFullName(),
            otp,
            otpService.getExpirationMinutes()
        );
        boolean sent = emailService.sendHtmlEmail(
            normalizedEmail,
            "Your new Glow Beauty verification OTP",
            html
        );

        String msg = sent
            ? "A new verification OTP has been sent to " + normalizedEmail + "."
            : "New OTP generated. Configure SMTP in .env to deliver emails.";

        return new OtpStatusResponse(true, normalizedEmail, otpService.getResendCooldownSeconds(), msg);
    }

    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password."));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
        }

        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Your account has been deactivated. Contact customer support.");
        }

        if (!user.isEmailVerified()) {
            throw new ApiException(
                HttpStatus.FORBIDDEN,
                "Please verify your email address with the OTP sent to your inbox before logging in.",
                "EMAIL_NOT_VERIFIED"
            );
        }

        String token = tokenService.generateToken(user);
        return new AuthResponse(
            token,
            toProfile(user),
            "Welcome back, " + user.getFullName() + "!"
        );
    }

    @Transactional
    public OtpStatusResponse requestLoginOtp(ResendOtpRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No account found for this email. Please register first."));

        if ("ADMIN".equalsIgnoreCase(user.getRole())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Administrators must sign in via the Admin Portal with password.");
        }

        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Your account has been deactivated. Contact customer support.");
        }

        String otp = otpService.issueOtp(
            normalizedEmail,
            OtpService.PURPOSE_LOGIN_OTP,
            null,
            true
        );

        String html = emailTemplateService.buildAccountVerificationOtpEmail(
            user.getFullName(),
            otp,
            otpService.getExpirationMinutes()
        );
        boolean sent = emailService.sendHtmlEmail(
            normalizedEmail,
            "Your Glow Beauty Sign-In OTP",
            html
        );

        String msg = sent
            ? "A 6-digit sign-in OTP has been sent to " + normalizedEmail + "."
            : "Sign-in OTP generated for " + normalizedEmail + ". Configure SMTP credentials in .env to deliver emails.";

        return new OtpStatusResponse(true, normalizedEmail, otpService.getResendCooldownSeconds(), msg);
    }

    @Transactional
    public AuthResponse verifyLoginOtp(VerifyOtpRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No account found for this email."));

        if ("ADMIN".equalsIgnoreCase(user.getRole())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Administrators must sign in via the Admin Portal with password.");
        }

        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Your account has been deactivated. Contact customer support.");
        }

        otpService.verifyOtp(normalizedEmail, OtpService.PURPOSE_LOGIN_OTP, null, request.otp());

        if (!user.isEmailVerified()) {
            user.setEmailVerified(true);
            user.setVerifiedAt(Instant.now());
            user = userRepository.save(user);
        }

        String token = tokenService.generateToken(user);
        return new AuthResponse(
            token,
            toProfile(user),
            "Welcome back, " + user.getFullName() + "!"
        );
    }

    public AuthResponse adminLogin(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid administrator credentials."));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid administrator credentials.");
        }

        if (!"ADMIN".equalsIgnoreCase(user.getRole())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied. Administrator privileges required.");
        }

        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This administrator account is deactivated.");
        }

        String token = tokenService.generateToken(user);
        return new AuthResponse(
            token,
            toProfile(user),
            "Welcome, Administrator " + user.getFullName() + "."
        );
    }

    @Transactional
    public String requestPasswordReset(ForgotPasswordRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);

        if (user == null || !user.isActive()) {
            return "If an account exists for " + normalizedEmail + ", a password reset link has been sent.";
        }

        List<PasswordResetToken> previousTokens = resetTokenRepository.findByUserIdAndUsedFalse(user.getId());
        for (PasswordResetToken prev : previousTokens) {
            prev.setUsed(true);
            resetTokenRepository.save(prev);
        }

        byte[] rawBytes = new byte[32];
        SECURE_RANDOM.nextBytes(rawBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(rawBytes);

        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUser(user);
        resetToken.setTokenHash(hashResetToken(rawToken));
        resetToken.setExpiresAt(Instant.now().plus(Duration.ofMinutes(resetExpirationMinutes)));
        resetToken.setUsed(false);
        resetTokenRepository.save(resetToken);

        String separator = frontendUrl.contains("?") ? "&" : "?";
        String resetLink = frontendUrl + separator + "resetToken=" + rawToken;

        String html = emailTemplateService.buildPasswordResetEmail(
            user.getFullName(),
            resetLink,
            resetExpirationMinutes
        );
        emailService.sendHtmlEmail(
            user.getEmail(),
            "Reset your Glow Beauty Store password",
            html
        );

        return "If an account exists for " + normalizedEmail + ", a password reset link has been sent.";
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "New password and confirm password do not match.");
        }

        String tokenHash = hashResetToken(request.token().trim());
        PasswordResetToken resetToken = resetTokenRepository.findByTokenHash(tokenHash)
            .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid password reset link."));

        if (resetToken.isUsed()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This password reset link has already been used.");
        }

        if (Instant.now().isAfter(resetToken.getExpiresAt())) {
            resetToken.setUsed(true);
            resetTokenRepository.save(resetToken);
            throw new ApiException(HttpStatus.BAD_REQUEST, "This password reset link has expired. Please request a new one.");
        }

        User user = resetToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        if (!user.isEmailVerified()) {
            user.setEmailVerified(true);
            user.setVerifiedAt(Instant.now());
        }
        userRepository.save(user);

        resetToken.setUsed(true);
        resetTokenRepository.save(resetToken);
    }

    public UserProfileDto getProfile(Long userId) {
        User user = getUserEntity(userId);
        return toProfile(user);
    }

    public User getUserEntity(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User session is no longer valid."));
        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Your account has been deactivated.");
        }
        return user;
    }

    private String hashResetToken(String rawToken) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest((resetSecret + "|" + rawToken).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to hash reset token", ex);
        }
    }

    private String normalizeIndianPhone(String rawPhone) {
        String digits = rawPhone.replaceAll("\\D", "");
        if (digits.length() == 12 && digits.startsWith("91")) {
            digits = digits.substring(2);
        }
        return "+91" + digits;
    }

    public UserProfileDto toProfile(User user) {
        return new UserProfileDto(
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            user.getPhone(),
            user.getRole(),
            user.isEmailVerified(),
            user.isActive()
        );
    }
}
