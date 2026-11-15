package com.ecol.authService.dto.userRegisteredEvent;

import com.ecol.authService.enums.UserRole;

import java.time.Instant;

public record UserRegisteredEvent(
        String userId,
        String email,
        String firstName,
        String lastName,
        UserRole role,
        Instant occurredAt
) {}