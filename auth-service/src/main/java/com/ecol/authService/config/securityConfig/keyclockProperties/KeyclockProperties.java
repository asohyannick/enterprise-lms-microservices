package com.ecol.authService.config.securityConfig.keyclockProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "keycloak")
public record KeyclockProperties(
        String serverUrl,
        String realm,
        String clientId,
        String clientSecret
) {
    private String realmBase() {
        return serverUrl + "/realms/" + realm;
    }

    public String tokenUrl()  { return realmBase() + "/protocol/openid-connect/token"; }
    public String logoutUrl() { return realmBase() + "/protocol/openid-connect/logout"; }
    public String adminUsersUrl() { return serverUrl + "/admin/realms/" + realm + "/users"; }
    public String adminBase() { return serverUrl + "/admin/realms/" + realm; }
}