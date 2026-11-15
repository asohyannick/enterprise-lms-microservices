package com.ecol.authService.config.kafkaConfig;
public final class KafkaTopics {
    private KafkaTopics() {}
    public static final String USER_REGISTERED = "user.registered";
    public static final String ACCOUNT_LOCKED  = "account.locked";
    public static final String AUTH_NOTIFICATION = "auth.notification";

}
