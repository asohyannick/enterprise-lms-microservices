package com.ecol.notificationService.dto.emailLogResponse;

import com.ecol.notificationService.entity.EmailLog;
import com.ecol.notificationService.enums.AuthEventType;
import com.ecol.notificationService.enums.EmailStatus;

import java.time.Instant;
import java.util.UUID;

public record EmailLogResponse(
        UUID id,
        AuthEventType eventType,
        String userId,
        String recipientEmail,
        String subject,
        EmailStatus status,
        String providerMessageId,
        String errorMessage,
        int attempts,
        Instant sentAt,
        Instant createdAt
) {
    public static EmailLogResponse from(EmailLog e) {
        return new EmailLogResponse(
                e.getId(), e.getEventType(), e.getUserId(), e.getRecipientEmail(), e.getSubject(),
                e.getStatus(), e.getProviderMessageId(), e.getErrorMessage(), e.getAttempts(),
                e.getSentAt(), e.getCreatedAt());
    }
}