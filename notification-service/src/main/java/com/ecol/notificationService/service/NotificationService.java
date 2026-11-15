package com.ecol.notificationService.service;
import com.ecol.notificationService.dto.authNotificationEvent.AuthNotificationEvent;
import com.ecol.notificationService.entity.EmailLog;
import com.ecol.notificationService.enums.EmailStatus;
import com.ecol.notificationService.exception.EmailDeliveryException;
import com.ecol.notificationService.repository.EmailLogRepository;
import com.ecol.notificationService.service.emailContentService.EmailContentService;
import com.ecol.notificationService.service.emailSender.EmailSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final EmailLogRepository emailLogRepository;
    private final EmailContentService contentService;
    private final EmailSender emailSender;

    /**
     * Turns one auth event into one email. Safe to call twice for the same Kafka record:
     * an already-SENT record is skipped. On provider failure the row is marked FAILED and the exception is
     * rethrown so the Kafka error handler can retry.
     */
    public void process(AuthNotificationEvent event, String sourceKey) {
        if (event.type() == null || event.email() == null || event.email().isBlank()) {
            log.warn("Ignoring malformed event {}", sourceKey);
            return;
        }

        Optional<EmailContentService.RenderedEmail> content = contentService.render(event);
        if (content.isEmpty()) {
            log.debug("No email configured for event type {}", event.type());
            return;
        }

        EmailLog entry = emailLogRepository.findBySourceKey(sourceKey)
                .orElseGet(() -> newEntry(event, sourceKey, content.get().subject()));
        if (entry.getStatus() == EmailStatus.SENT) {
            log.info("Email for {} already sent, skipping duplicate delivery", sourceKey);
            return;
        }
        entry.setStatus(EmailStatus.PENDING);
        entry.setAttempts(entry.getAttempts() + 1);
        entry = emailLogRepository.save(entry);

        try {
            String messageId = emailSender.send(event.email(), content.get().subject(), content.get().html());
            entry.setStatus(EmailStatus.SENT);
            entry.setProviderMessageId(messageId);
            entry.setSentAt(Instant.now());
            entry.setErrorMessage(null);
            emailLogRepository.save(entry);
            log.info("Email sent | type={} | userId={} | resendId={}", event.type(), event.userId(), messageId);
        } catch (EmailDeliveryException e) {
            entry.setStatus(EmailStatus.FAILED);
            entry.setErrorMessage(truncate(e.getMessage(), 1000));
            emailLogRepository.save(entry);
            log.error("Email failed | type={} | userId={} | {}", event.type(), event.userId(), e.getMessage());
            throw e;
        }
    }

    private EmailLog newEntry(AuthNotificationEvent event, String sourceKey, String subject) {
        EmailLog entry = new EmailLog();
        entry.setSourceKey(sourceKey);
        entry.setEventType(event.type());
        entry.setUserId(event.userId());
        entry.setRecipientEmail(event.email());
        entry.setSubject(subject);
        entry.setStatus(EmailStatus.PENDING);
        return entry;
    }

    private String truncate(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }
}