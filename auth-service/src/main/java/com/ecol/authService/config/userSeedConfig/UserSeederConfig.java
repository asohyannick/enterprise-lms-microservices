package com.ecol.authService.config.userSeedConfig;
import com.ecol.authService.config.securityConfig.keycloakClient.KeycloakClient;
import com.ecol.authService.config.securityConfig.keycloakUser.KeycloakUser;
import com.ecol.authService.entity.User;
import com.ecol.authService.enums.UserRole;
import com.ecol.authService.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.web.client.HttpClientErrorException;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Seeds one account per staff role into Keycloak AND the auth database, on startup.
 *
 * For every value of {@link UserRole}, it reads two settings (environment variables / .env):
 *     <ROLE>_EMAIL      e.g. REGISTRAR_EMAIL
 *     <ROLE>_PASSWORD   e.g. REGISTRAR_PASSWORD
 * Roles without an email configured are skipped.
 *
 * Idempotent: a user that already exists is never created twice, in either system.
 * Passwords are hashed by Keycloak (the database never stores passwords).
 * Disable with app.seed.users.enabled=false.
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed.users.enabled", havingValue = "true", matchIfMissing = true)
public class UserSeederConfig {

    private final UserRepository userRepository;
    private final KeycloakClient keycloak;
    private final Environment env;

    @Bean
    ApplicationRunner userSeeder() {
        return args -> seedAll();
    }

    private void seedAll() {
        int created = 0, skipped = 0, failed = 0;

        for (UserRole role : UserRole.values()) {
            String email = setting(role.name() + "_EMAIL");
            if (email == null) continue;

            String password = setting(role.name() + "_PASSWORD");
            if (password == null) {
                log.warn("Seed skipped for {}: {}_PASSWORD is not set", role, role);
                failed++;
                continue;
            }

            try {
                if (seedUser(role, email.toLowerCase(), password)) created++; else skipped++;
            } catch (Exception e) {
                failed++;
                log.error("Seeding failed for role {} ({}): {}", role, email, e.getMessage());
            }
        }
        log.info("User seeding finished: {} created, {} already existed / skipped, {} failed", created, skipped, failed);
    }

    /** @return true if anything was created, false if the user already existed. */
    private boolean seedUser(UserRole role, String email, String password) {
        Optional<User> inDb = userRepository.findByEmail(email);
        Optional<KeycloakUser> inKeycloak = keycloak.findByEmail(email);

        if (inDb.isPresent() && inKeycloak.isPresent()) {
            log.debug("Seed {} already present in database and Keycloak", role);
            return false;
        }
        if (inDb.isPresent()) {
            log.warn("Seed {}: {} exists in the database but not in Keycloak. "
                    + "Delete the database row (or create the Keycloak user manually) and restart.", role, email);
            return false;
        }

        // 1) Keycloak: reuse the user if it already exists, otherwise create it (enabled + email verified)
        String keycloakId;
        boolean createdInKeycloak = false;
        if (inKeycloak.isPresent()) {
            keycloakId = inKeycloak.get().id();
            keycloak.updateUser(keycloakId, Map.of("enabled", true, "emailVerified", true));
        } else {
            String[] name = displayName(role);
            try {
                keycloakId = keycloak.createUser(email, password, name[0], name[1], true);
                createdInKeycloak = true;
            } catch (HttpClientErrorException.Conflict e) {
                keycloakId = keycloak.findByEmail(email).orElseThrow().id();
            }
        }

        try {
            keycloak.ensureRealmRole(role.name());
            keycloak.assignRealmRole(keycloakId, role.name());

            String[] name = displayName(role);
            User user = new User();
            user.setId(UUID.fromString(keycloakId));
            user.setEmail(email);
            user.setFirstName(name[0]);
            user.setLastName(name[1]);
            user.setRole(role);
            user.setAccountVerified(true);
            user.setOtpCodeVerified(true);
            userRepository.save(user);
        } catch (RuntimeException e) {
            if (createdInKeycloak) {
                try { keycloak.deleteUser(keycloakId); }
                catch (RuntimeException cleanup) {
                    log.error("Could not roll back Keycloak user {}", keycloakId);
                }
            }
            throw e;
        }

        log.info("Seeded {} ({})", role, email);
        return true;
    }

    private String setting(String key) {
        String value = env.getProperty(key);
        return value == null || value.isBlank() ? null : value.trim();
    }

    /** SUPER_ADMIN -> ["Super Admin", "Account"] */
    private String[] displayName(UserRole role) {
        String first = Arrays.stream(role.name().split("_"))
                .map(w -> w.charAt(0) + w.substring(1).toLowerCase())
                .collect(Collectors.joining(" "));
        return new String[]{first, "Account"};
    }
}