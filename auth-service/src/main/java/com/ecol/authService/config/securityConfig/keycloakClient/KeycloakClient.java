package com.ecol.authService.config.securityConfig.keycloakClient;
import com.ecol.authService.config.securityConfig.keycloakUser.KeycloakUser;
import com.ecol.authService.config.securityConfig.keyclockProperties.KeyclockProperties;
import com.ecol.authService.dto.tokenResponse.TokenResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class KeycloakClient {

    private final KeyclockProperties props;
    private final RestClient http = RestClient.create();

    private String adminToken;
    private Instant adminTokenExpiry = Instant.EPOCH;

    public TokenResponse passwordGrant(String username, String password) {
        var f = form("password");
        f.add("username", username); f.add("password", password); f.add("scope", "openid");
        return token(f);
    }

    public TokenResponse refreshGrant(String refreshToken) {
        var f = form("refresh_token");
        f.add("refresh_token", refreshToken);
        return token(f);
    }

    public void logout(String refreshToken) {
        var f = new LinkedMultiValueMap<String, String>();
        f.add("client_id", props.clientId());
        f.add("client_secret", props.clientSecret());
        f.add("refresh_token", refreshToken);
        http.post().uri(props.logoutUrl()).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(f).retrieve().toBodilessEntity();
    }

    // ── admin API ───────────────────────────────────────────
    /** Creates the user and returns its Keycloak id (taken from the Location header). */
    public String createUser(String email, String password, String firstName, String lastName, boolean enabled) {
        Map<String, Object> body = Map.of(
                "username", email, "email", email,
                "firstName", firstName == null ? "" : firstName,
                "lastName", lastName == null ? "" : lastName,
                "enabled", enabled, "emailVerified", enabled,
                "credentials", List.of(Map.of("type", "password", "value", password, "temporary", false)));

        URI location = http.post().uri(props.adminBase() + "/users")
                .header(HttpHeaders.AUTHORIZATION, bearer()).contentType(MediaType.APPLICATION_JSON)
                .body(body).retrieve().toBodilessEntity().getHeaders().getLocation();
        if (location == null)
            throw new IllegalStateException("Keycloak did not return a Location header for the created user");
        String path = location.getPath();
        return path.substring(path.lastIndexOf('/') + 1);
    }

    /** Creates the realm role if it does not exist yet (safe to call repeatedly). */
    public void ensureRealmRole(String roleName) {
        try {
            http.get().uri(props.adminBase() + "/roles/{r}", roleName)
                    .header(HttpHeaders.AUTHORIZATION, bearer()).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound e) {
            try {
                http.post().uri(props.adminBase() + "/roles")
                        .header(HttpHeaders.AUTHORIZATION, bearer()).contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("name", roleName)).retrieve().toBodilessEntity();
            } catch (HttpClientErrorException.Conflict ignored) {}
        }
    }

    public void assignRealmRole(String userId, String roleName) {
        Map<?, ?> role = http.get().uri(props.adminBase() + "/roles/{r}", roleName)
                .header(HttpHeaders.AUTHORIZATION, bearer()).retrieve().body(Map.class);
        http.post().uri(props.adminBase() + "/users/{id}/role-mappings/realm", userId)
                .header(HttpHeaders.AUTHORIZATION, bearer()).contentType(MediaType.APPLICATION_JSON)
                .body(List.of(role)).retrieve().toBodilessEntity();
    }

    public Optional<KeycloakUser> findByEmail(String email) {
        KeycloakUser[] arr = http.get().uri(props.adminBase() + "/users?email={e}&exact=true", email)
                .header(HttpHeaders.AUTHORIZATION, bearer()).retrieve().body(KeycloakUser[].class);
        return arr == null || arr.length == 0 ? Optional.empty() : Optional.of(arr[0]);
    }

    public Optional<KeycloakUser> findById(String id) {
        try {
            return Optional.ofNullable(http.get().uri(props.adminBase() + "/users/{id}", id)
                    .header(HttpHeaders.AUTHORIZATION, bearer()).retrieve().body(KeycloakUser.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        }
    }

    public List<KeycloakUser> listUsers(int page, int size, String search) {
        String url = props.adminBase() + "/users?first={f}&max={m}" + (search == null ? "" : "&search={s}");
        var spec = search == null ? http.get().uri(url, page * size, size)
                : http.get().uri(url, page * size, size, search);
        KeycloakUser[] arr = spec.header(HttpHeaders.AUTHORIZATION, bearer()).retrieve().body(KeycloakUser[].class);
        return arr == null ? List.of() : List.of(arr);
    }

    public void updateUser(String id, Map<String, Object> partial) {
        http.put().uri(props.adminBase() + "/users/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, bearer()).contentType(MediaType.APPLICATION_JSON)
                .body(partial).retrieve().toBodilessEntity();
    }

    public void resetPassword(String id, String newPassword) {
        http.put().uri(props.adminBase() + "/users/{id}/reset-password", id)
                .header(HttpHeaders.AUTHORIZATION, bearer()).contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("type", "password", "value", newPassword, "temporary", false))
                .retrieve().toBodilessEntity();
    }

    public void logoutAllSessions(String id) {
        http.post().uri(props.adminBase() + "/users/{id}/logout", id)
                .header(HttpHeaders.AUTHORIZATION, bearer()).retrieve().toBodilessEntity();
    }

    public void deleteUser(String id) {
        http.delete().uri(props.adminBase() + "/users/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, bearer()).retrieve().toBodilessEntity();
    }

    private LinkedMultiValueMap<String, String> form(String grantType) {
        var f = new LinkedMultiValueMap<String, String>();
        f.add("grant_type", grantType);
        f.add("client_id", props.clientId());
        f.add("client_secret", props.clientSecret());
        return f;
    }

    private TokenResponse token(MultiValueMap<String, String> f) {
        return http.post().uri(props.tokenUrl()).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(f).retrieve().body(TokenResponse.class);
    }

    private String bearer() { return "Bearer " + adminToken(); }

    /** Service-account token, cached until shortly before expiry. */
    private synchronized String adminToken() {
        if (adminToken == null || Instant.now().isAfter(adminTokenExpiry)) {
            TokenResponse t = token(form("client_credentials"));
            adminToken = t.accessToken();
            adminTokenExpiry = Instant.now().plusSeconds(Math.max(t.expiresIn() - 20, 5));
        }
        return adminToken;
    }

    public TokenResponse impersonate(String userId) {
        var f = form("urn:ietf:params:oauth:grant-type:token-exchange");
        f.add("subject_token", adminToken());
        f.add("requested_subject", userId);
        f.add("requested_token_type", "urn:ietf:params:oauth:token-type:refresh_token");
        return token(f);
    }
}