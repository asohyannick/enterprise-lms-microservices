package com.ecol.authService.dto.refreshRequestDto;

import jakarta.validation.constraints.NotBlank;

public record RefreshRequestDto(
        @NotBlank(message = "Refresh Token is required")
        String refreshToken
) { }
