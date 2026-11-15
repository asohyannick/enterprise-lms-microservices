package com.ecol.authService.config.kafkaConfig;

import com.ecol.authService.dto.authNotificationEvent.AuthNotificationEvent;
import com.ecol.authService.dto.userRegisteredEvent.UserRegisteredEvent;
import com.ecol.authService.enums.AuthEventType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Single entry point for everything auth-service publishes to Kafka.
 * AuthService calls these methods; other services (notification-service, etc.) consume the topics.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AuthEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    /** A new account exists (email signup or first Google sign-in). */
    public void publishUserRegistered(UserRegisteredEvent event) {
        send(KafkaTopics.USER_REGISTERED, event.userId(), "UserRegistered", event);
    }

    /**
     * Anything that should reach the user or be audited: OTP, magic link, password reset,
     * login, block/unblock, delete, etc. The consumer decides what to do from {@code type}.
     */
    public void publishNotification(AuthEventType type, String userId, String email,
                                    String firstName, Map<String, String> data) {
        var event = new AuthNotificationEvent(type, userId, email, firstName, data, Instant.now());
        send(KafkaTopics.AUTH_NOTIFICATION, userId, type.name(), event);
    }

    /** Security signal: account was locked after too many failed logins. */
    public void publishAccountLocked(String userId, String email, String reason) {
        var payload = new HashMap<String, Object>();
        payload.put("userId", userId);
        payload.put("email", email);
        payload.put("reason", reason);
        payload.put("lockedAt", Instant.now().toString());
        send(KafkaTopics.ACCOUNT_LOCKED, userId, "AccountLocked", payload);
    }

    private void send(String topic, String key, String eventName, Object payload) {
        kafkaTemplate.send(topic, key, payload).whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish {} | topic={} key={} | {}", eventName, topic, key, ex.getMessage());
            } else {
                log.info("Published {} | topic={} key={} partition={} offset={}", eventName, topic, key,
                        result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
            }
        });
    }
}