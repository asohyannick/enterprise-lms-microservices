package com.ecol.authService.config.securityConfig.keycloakUser;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Subset of Keycloak's UserRepresentation that auth-service cares about. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record KeycloakUser(
        String id,
        String username,
        String email,
        String firstName,
        String lastName,
        Boolean enabled,
        Boolean emailVerified
) {}