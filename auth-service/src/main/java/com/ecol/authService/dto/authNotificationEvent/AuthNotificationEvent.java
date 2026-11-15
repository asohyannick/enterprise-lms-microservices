package com.ecol.authService.dto.authNotificationEvent;

import com.ecol.authService.enums.AuthEventType;

import java.time.Instant;
import java.util.Map;

public record AuthNotificationEvent(
        AuthEventType type,
        String userId,
        String email,
        String firstName,
        Map<String, String> data,
        Instant occurredAt
) {}