package com.glowbeauty.backend.repository;

import com.glowbeauty.backend.entity.EmailOtp;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmailOtpRepository extends JpaRepository<EmailOtp, Long> {
    Optional<EmailOtp> findTopByEmailIgnoreCaseAndPurposeAndConsumedFalseOrderByCreatedAtDesc(
        String email,
        String purpose
    );

    Optional<EmailOtp> findTopByEmailIgnoreCaseAndPurposeAndReferenceIdAndConsumedFalseOrderByCreatedAtDesc(
        String email,
        String purpose,
        String referenceId
    );

    List<EmailOtp> findByEmailIgnoreCaseAndPurposeAndConsumedFalse(String email, String purpose);
}
