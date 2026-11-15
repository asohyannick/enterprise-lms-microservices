package com.ecol.authService.dto.verifyOtpRequestDto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record VerifyOtpRequestDto(
		
		@NotBlank(message = "OTP code is required")
		@Pattern(regexp = "\\d{6}")
		String otpCode
) {}