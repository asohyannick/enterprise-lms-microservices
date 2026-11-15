package com.ecol.authService.dto.resendOTPVerificationCode;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ResendOTPVerificationCode(
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be provided")
        String email
) { }
