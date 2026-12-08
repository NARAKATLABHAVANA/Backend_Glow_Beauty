package com.glowbeauty.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request and response DTOs for customer/admin authentication, OTP verification,
 * and password reset flows.
 */
public final class AuthDtos {

    private AuthDtos() {}

    public record RegisterRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Please enter a valid email address")
        String email,

        @NotBlank(message = "Mobile number is required")
        @Pattern(
            regexp = "^(\\+91)?[6-9][0-9]{9}$",
            message = "Please enter a valid 10-digit Indian mobile number after +91"
        )
        String phone,

        @NotBlank(message = "Password is required")
        @Size(min = 6, max = 100, message = "Password must be at least 6 characters")
        String password,

        @NotBlank(message = "Confirm password is required")
        String confirmPassword
    ) {}

    public record VerifyOtpRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Please enter a valid email address")
        String email,

        @NotBlank(message = "OTP is required")
        @Pattern(regexp = "^[0-9]{6}$", message = "OTP must be a 6-digit number")
        String otp
    ) {}

    public record ResendOtpRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Please enter a valid email address")
        String email
    ) {}

    public record LoginRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Please enter a valid email address")
        String email,

        @NotBlank(message = "Password is required")
        String password
    ) {}

    public record ForgotPasswordRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Please enter a valid email address")
        String email
    ) {}

    public record ResetPasswordRequest(
        @NotBlank(message = "Reset token is required")
        String token,

        @NotBlank(message = "New password is required")
        @Size(min = 6, max = 100, message = "New password must be at least 6 characters")
        String newPassword,

        @NotBlank(message = "Confirm password is required")
        String confirmPassword
    ) {}

    public record UserProfileDto(
        Long id,
        String fullName,
        String email,
        String phone,
        String role,
        boolean emailVerified,
        boolean active
    ) {}

    public record AuthResponse(
        String token,
        UserProfileDto user,
        String message
    ) {}

    public record RegisterResponse(
        boolean requiresVerification,
        String email,
        int resendCooldownSeconds,
        String message
    ) {}

    public record OtpStatusResponse(
        boolean success,
        String email,
        int resendCooldownSeconds,
        String message
    ) {}
}
