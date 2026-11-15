package com.ecol.notificationService.entity;

import com.ecol.notificationService.enums.AuthEventType;
import com.ecol.notificationService.enums.EmailStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

/**
 * One row per email we attempted to send. Doubles as an idempotency record:
 * sourceKey = "topic:partition:offset" of the Kafka message, so a redelivered message is never emailed twice.
 *
 * Deliberately does NOT store the event data (OTP codes, reset/magic-link tokens) or the email body.
 */
@Entity
@Table(
        name = "email_logs",
        uniqueConstraints = @UniqueConstraint(name = "uk_email_log_source_key", columnNames = "sourceKey"),
        indexes = {
                @Index(name = "idx_email_log_user_id", columnList = "userId"),
                @Index(name = "idx_email_log_status", columnList = "status")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class EmailLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 200)
    private String sourceKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private AuthEventType eventType;

    @Column(length = 64)
    private String userId;

    @Column(nullable = false, length = 256)
    private String recipientEmail;

    @Column(length = 255)
    private String subject;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EmailStatus status;

    /** Message id returned by Resend. */
    @Column(length = 100)
    private String providerMessageId;

    @Column(length = 1000)
    private String errorMessage;

    @Column(nullable = false)
    private int attempts;

    private Instant sentAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;
}