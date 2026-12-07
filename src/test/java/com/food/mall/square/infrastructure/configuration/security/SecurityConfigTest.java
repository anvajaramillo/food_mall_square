package com.food.mall.square.infrastructure.configuration.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecurityConfigTest {

    private static final String ROLE_PREFIX = "ROLE_";
    private static final String TOKEN_VALUE = "token";
    private static final String ALGORITHM_HEADER = "alg";
    private static final String HS256 = "HS256";
    private static final String USER_ID = "7";
    private static final String OWNER = "OWNER";
    private static final String ROLE_OWNER = ROLE_PREFIX + OWNER;

    private final JwtAuthenticationConverter converter = new SecurityConfig().jwtAuthenticationConverter();

    @Test
    void converterShouldMapRoleClaimToRoleAuthority() {
        Jwt jwt = aJwt().claim(SecurityConfig.ROLE_CLAIM, OWNER).build();

        AbstractAuthenticationToken authentication = converter.convert(jwt);

        // ROLE_ prefix so @PreAuthorize("hasRole('OWNER')") matches
        assertEquals(List.of(ROLE_OWNER), roleAuthorities(authentication));
    }

    @Test
    void converterShouldUseSubjectAsAuthenticationName() {
        Jwt jwt = aJwt().claim(SecurityConfig.ROLE_CLAIM, OWNER).build();

        AbstractAuthenticationToken authentication = converter.convert(jwt);

        // AuthenticatedUserAdapter reads the user id from here
        assertEquals(USER_ID, authentication.getName());
    }

    @Test
    void converterShouldReturnNoRoleAuthoritiesWhenRoleClaimIsMissing() {
        Jwt jwt = aJwt().build();

        AbstractAuthenticationToken authentication = converter.convert(jwt);

        assertTrue(roleAuthorities(authentication).isEmpty());
    }

    private static Jwt.Builder aJwt() {
        return Jwt.withTokenValue(TOKEN_VALUE)
                .header(ALGORITHM_HEADER, HS256)
                .subject(USER_ID);
    }

    // Spring Security 7 also adds a FACTOR_BEARER authority, so only ROLE_ ones are checked
    private static List<String> roleAuthorities(AbstractAuthenticationToken authentication) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith(ROLE_PREFIX))
                .toList();
    }
}