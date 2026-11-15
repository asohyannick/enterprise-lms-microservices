package com.ecol.notificationService.config.openAPISwagger;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenAPISwaggerConfig {

    private static final String BEARER = "bearerAuth";

    @Bean
    public OpenAPI notificationServiceOpenAPI(@Value("${api.version:v1}") String apiVersion) {
        return new OpenAPI()
                .info(new Info()
                        .title("Notification Service API")
                        .description("Sends emails in response to events published by auth-service and other services, "
                                + "and exposes the email delivery log.")
                        .version(apiVersion))
                .components(new Components().addSecuritySchemes(BEARER,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}