package com.food.mall.square.infrastructure.out.security.adapter;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuthenticatedUserAdapterTest {

    private static final String TOKEN_VALUE = "token";
    private static final String ALGORITHM_HEADER = "alg";
    private static final String HS256 = "HS256";
    private static final Long USER_ID = 7L;
    private static final String NON_NUMERIC_SUBJECT = "abc";

    private final AuthenticatedUserAdapter authenticatedUserAdapter = new AuthenticatedUserAdapter();

    // the security context is static (ThreadLocal), so it is cleaned to not affect other tests
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getAuthenticatedUserIdShouldReturnTheSubjectOfTheToken() {
        authenticateWithSubject(String.valueOf(USER_ID));

        assertEquals(USER_ID, authenticatedUserAdapter.getAuthenticatedUserId());
    }

    @Test
    void getAuthenticatedUserIdShouldFailWhenSubjectIsNotNumeric() {
        authenticateWithSubject(NON_NUMERIC_SUBJECT);

        assertThrows(NumberFormatException.class, authenticatedUserAdapter::getAuthenticatedUserId);
    }

    private static void authenticateWithSubject(String subject) {
        Jwt jwt = Jwt.withTokenValue(TOKEN_VALUE)
                .header(ALGORITHM_HEADER, HS256)
                .subject(subject)
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }
}