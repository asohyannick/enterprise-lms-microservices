package com.ecol.notificationService.exception;

/** Thrown when the email provider (Resend) rejects or fails to send a message. */
public class EmailDeliveryException extends RuntimeException {
    public EmailDeliveryException(String message, Throwable cause) {
        super(message, cause);
    }
}
