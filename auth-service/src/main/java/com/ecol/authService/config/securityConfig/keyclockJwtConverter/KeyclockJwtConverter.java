package com.ecol.authService.config.securityConfig.keyclockJwtConverter;

import com.ecol.authService.config.securityConfig.keyclockProperties.KeyclockProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
@RequiredArgsConstructor
public class KeyclockJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final KeyclockProperties props;

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Set<GrantedAuthority> authorities = Stream.concat(realmRoles(jwt), clientRoles(jwt))
                .map(r -> new SimpleGrantedAuthority("ROLE_" + r.toUpperCase()))
                .collect(Collectors.toSet());

        String principal = Optional.ofNullable(jwt.getClaimAsString("preferred_username"))
                .orElse(jwt.getSubject());
        return new JwtAuthenticationToken(jwt, authorities, principal);
    }

    @SuppressWarnings("unchecked")
    private Stream<String> realmRoles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess == null) return Stream.empty();
        return ((Collection<String>) realmAccess.getOrDefault("roles", List.of())).stream();
    }

    @SuppressWarnings("unchecked")
    private Stream<String> clientRoles(Jwt jwt) {
        Map<String, Object> resourceAccess = jwt.getClaimAsMap("resource_access");
        if (resourceAccess == null) return Stream.empty();
        Map<String, Object> client = (Map<String, Object>) resourceAccess.get(props.clientId());
        if (client == null) return Stream.empty();
        return ((Collection<String>) client.getOrDefault("roles", List.of())).stream();
    }
}