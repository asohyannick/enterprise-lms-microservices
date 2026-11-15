package com.ecol.notificationService.config.kafkaConsumerConfig;
import com.ecol.notificationService.dto.authNotificationEvent.AuthNotificationEvent;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.util.backoff.FixedBackOff;

import java.util.Map;

@Slf4j
@EnableKafka
@Configuration
public class KafkaConsumerConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Value("${spring.kafka.consumer.group-id}")
    private String groupId;

    @Bean
    public ConsumerFactory<String, AuthNotificationEvent> authNotificationConsumerFactory() {
        // useHeadersIfPresent = false: auth-service's JSON carries its own class name in a type header,
        // which does not exist in this service. Always deserialize into our local record instead.
        JsonDeserializer<AuthNotificationEvent> json = new JsonDeserializer<>(AuthNotificationEvent.class, false);

        Map<String, Object> props = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers,
                ConsumerConfig.GROUP_ID_CONFIG, groupId,
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false
        );
        // ErrorHandlingDeserializer: one malformed message is logged and skipped instead of blocking the partition
        return new DefaultKafkaConsumerFactory<>(props, new StringDeserializer(), new ErrorHandlingDeserializer<>(json));
    }

    /** Retries a failed record 3 times, 3 seconds apart (e.g. Resend briefly down), then logs it and moves on. */
    @Bean
    public DefaultErrorHandler authNotificationErrorHandler() {
        return new DefaultErrorHandler(
                (record, ex) -> log.error("Giving up on record {}-{}@{} after retries: {}",
                        record.topic(), record.partition(), record.offset(), ex.getMessage()),
                new FixedBackOff(3000L, 3L));
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, AuthNotificationEvent> authNotificationListenerFactory(
            ConsumerFactory<String, AuthNotificationEvent> authNotificationConsumerFactory,
            DefaultErrorHandler authNotificationErrorHandler) {

        var factory = new ConcurrentKafkaListenerContainerFactory<String, AuthNotificationEvent>();
        factory.setConsumerFactory(authNotificationConsumerFactory);
        factory.setCommonErrorHandler(authNotificationErrorHandler);
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.RECORD);
        return factory;
    }
}