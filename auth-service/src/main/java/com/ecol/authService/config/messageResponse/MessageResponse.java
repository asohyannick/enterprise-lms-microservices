package com.ecol.authService.config.messageResponse;

import java.time.Instant;

public record MessageResponse<T>(String message, int statusCode, T data, Instant time) {

    public static MessageResponse<Void> ok(String message) {
        return new MessageResponse<>(message, 200, null, Instant.now());
    }

    public static MessageResponse<Void> created(String message) {
        return new MessageResponse<>(message, 201, null, Instant.now());
    }

    public static <T> MessageResponse<T> ok(String message, T data) {
        return new MessageResponse<>(message, 200, data, Instant.now());
    }

    public static MessageResponse<Void> error(String message, int statusCode) {
        return new MessageResponse<>(message, statusCode, null, Instant.now());
    }
}