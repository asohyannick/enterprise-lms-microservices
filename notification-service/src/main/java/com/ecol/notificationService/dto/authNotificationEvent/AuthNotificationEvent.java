package com.ecol.notificationService.dto.authNotificationEvent;

import com.ecol.notificationService.enums.AuthEventType;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.Map;

/**
 * Mirror of auth-service's AuthNotificationEvent (topic: auth.notification).
 * The component names are the JSON field names, so they MUST match the record in auth-service exactly.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AuthNotificationEvent(
        AuthEventType type,
        String userId,
        String email,
        String firstName,
        Map<String, String> data,
        Instant occurredAt
) {}