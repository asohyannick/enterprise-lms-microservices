package com.ecol.notificationService.service.emailSender;
import com.ecol.notificationService.config.resendEmailConfig.ResendEmailConfig;
import com.ecol.notificationService.exception.EmailDeliveryException;
import com.resend.Resend;
import com.resend.core.exception.ResendException;
import com.resend.services.emails.model.CreateEmailOptions;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/** Thin wrapper around the Resend SDK. */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailSender {

    private final Resend resend;
    private final ResendEmailConfig config;

    /** @return Resend's message id */
    public String send(String to, String subject, String html) {
        CreateEmailOptions options = CreateEmailOptions.builder()
                .from(config.formattedSender())
                .to(to)
                .subject(subject)
                .html(html)
                .build();
        try {
            return resend.emails().send(options).getId();
        } catch (ResendException e) {
            throw new EmailDeliveryException("Resend failed to send email: " + e.getMessage(), e);
        }
    }
}