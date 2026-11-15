package com.ecol.notificationService.config.authEventListener;

import com.ecol.notificationService.dto.authNotificationEvent.AuthNotificationEvent;
import com.ecol.notificationService.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Subscribes to everything auth-service publishes for notification-service. */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthEventListener {

    private final NotificationService notificationService;

    @KafkaListener(
            topics = "${app.kafka.topics.auth-notification}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "authNotificationListenerFactory")
    public void onAuthNotification(ConsumerRecord<String, AuthNotificationEvent> record) {
        AuthNotificationEvent event = record.value();
        if (event == null) {
            log.warn("Ignoring empty message {}-{}@{}", record.topic(), record.partition(), record.offset());
            return;
        }
        String sourceKey = record.topic() + ":" + record.partition() + ":" + record.offset();
        log.info("Received {} | userId={} | source={}", event.type(), event.userId(), sourceKey);
        notificationService.process(event, sourceKey);
    }
}