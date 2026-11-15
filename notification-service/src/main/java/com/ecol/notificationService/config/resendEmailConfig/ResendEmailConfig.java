package com.ecol.notificationService.config.resendEmailConfig;

import com.resend.Resend;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

/**
 * Binds the "resend.*" properties (fed by RESEND_API_KEY / RESEND_SENDER_EMAIL / RESEND_SENDER_NAME)
 * and exposes the Resend client as a bean. The service fails at startup if any value is missing.
 */
@Getter
@Setter
@NoArgsConstructor
@Validated
@Configuration
@ConfigurationProperties(prefix = "resend")
public class ResendEmailConfig {

    @NotBlank
    private String apiKey;

    @NotBlank
    @Email
    private String senderEmail;

    @NotBlank
    private String senderName;

    @Bean
    public Resend resendClient() {
        return new Resend(apiKey);
    }

    /** "Display Name <address@domain>" as expected by Resend's `from` field. */
    public String formattedSender() {
        return senderName + " <" + senderEmail + ">";
    }
}