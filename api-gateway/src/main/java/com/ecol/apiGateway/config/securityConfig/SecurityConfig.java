package com.ecol.apiGateway.config.securityConfig;
import com.ecol.apiGateway.filter.gatewayAccessDeniedHandler.GatewayAccessDeniedHandler;
import com.ecol.apiGateway.filter.gatewayAuthEntryPoint.GatewayAuthEntryPoint;
import com.ecol.apiGateway.filter.rateLimitFilter.RateLimitFilter;
import jakarta.servlet.DispatcherType;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.util.AntPathMatcher;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
@EnableMethodSecurity
public class SecurityConfig {

    private final GatewayAuthEntryPoint authEntryPoint;
    private final GatewayAccessDeniedHandler accessDeniedHandler;
    private final RateLimitFilter rateLimitFilter;

    @Value("${api.version}")
    private String apiVersion;

    /**
     * Every path that needs no authentication. Single source of truth: used both to permit
     * the requests and to make the bearer-token resolver ignore any Authorization header on them.
     * Keep the auth routes in sync with auth-service's SecurityConfig. Admin routes (block, unblock,
     * delete, users) are deliberately NOT listed, so they still require a valid token.
     */
    private List<String> publicPaths() {
        String authBase = "/api/" + apiVersion + "/auth";
        return List.of(
                authBase + "/register",
                authBase + "/verify-otp",
                authBase + "/resend-otp",
                authBase + "/login",
                authBase + "/google-login",
                authBase + "/refresh",
                authBase + "/logout",
                authBase + "/forgot-password",
                authBase + "/reset-password/**",
                authBase + "/passwordless/send",
                authBase + "/passwordless/resend",
                authBase + "/passwordless/verify",
                "/actuator/health/**",
                "/v3/api-docs/**",
                "/*/v3/api-docs/**",
                "/swagger-ui/**",
                "/swagger-ui.html"
        );
    }

    /**
     * Skips token extraction on public paths, so a stale/expired Authorization header sent to
     * /login, /refresh, etc. is never validated (and never causes a 401). Protected paths behave as usual.
     */
    @Bean
    BearerTokenResolver bearerTokenResolver() {
        DefaultBearerTokenResolver delegate = new DefaultBearerTokenResolver();
        AntPathMatcher matcher = new AntPathMatcher();
        List<String> publicPaths = publicPaths();

        return request -> {
            String path = request.getRequestURI().substring(request.getContextPath().length());
            for (String pattern : publicPaths) {
                if (matcher.match(pattern, path)) {
                    return null;
                }
            }
            return delegate.resolve(request);
        };
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
                        .requestMatchers(publicPaths().toArray(String[]::new)).permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth
                        .bearerTokenResolver(bearerTokenResolver())
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakConverter()))
                        .authenticationEntryPoint(authEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler));
        http.addFilterAfter(rateLimitFilter, BearerTokenAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    JwtAuthenticationConverter keycloakConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setPrincipalClaimName("preferred_username");
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
            if (realmAccess == null || !(realmAccess.get("roles") instanceof Collection<?> roles)) {
                return List.of();
            }
            return roles.stream()
                    .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role))
                    .toList();
        });
        return converter;
    }
}