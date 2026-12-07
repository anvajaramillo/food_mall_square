package com.food.mall.square.infrastructure.configuration;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.util.context.Context;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class HttpClientConfigTest {

    private static final String BASE_URL = "http://localhost:8081";
    private static final String USER_PATH = "/api/v1/users/7";
    private static final String TOKEN_VALUE = "header.payload.signature";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String ALGORITHM_HEADER = "alg";
    private static final String HS256 = "HS256";
    private static final String USER_ID = "7";
    // key where Spring Security copies the current authentication for WebClient filters
    private static final String SECURITY_CONTEXT_ATTRIBUTES = "org.springframework.security.SECURITY_CONTEXT_ATTRIBUTES";

    private final AtomicReference<ClientRequest> sentRequest = new AtomicReference<>();
    private final WebClient usersWebClient = new HttpClientConfig().usersWebClient(
            WebClient.builder().exchangeFunction(this::captureRequest), BASE_URL);

    @Test
    void usersWebClientShouldForwardTheBearerTokenOfTheCurrentUser() {
        Authentication authentication = new JwtAuthenticationToken(aJwt());

        callUsersService(Context.of(SECURITY_CONTEXT_ATTRIBUTES, Map.of(Authentication.class, authentication)));

        assertEquals(BEARER_PREFIX + TOKEN_VALUE, sentRequest.get().headers().getFirst(HttpHeaders.AUTHORIZATION));
    }

    @Test
    void usersWebClientShouldNotAddAuthorizationHeaderWithoutAuthentication() {
        callUsersService(Context.empty());

        assertFalse(sentRequest.get().headers().containsHeader(HttpHeaders.AUTHORIZATION));
    }

    private void callUsersService(Context context) {
        usersWebClient.get().uri(USER_PATH)
                .retrieve()
                .toBodilessEntity()
                .contextWrite(context)
                .block();
    }

    // fake users service: stores the request and answers 200 without calling the network
    private Mono<ClientResponse> captureRequest(ClientRequest request) {
        sentRequest.set(request);
        return Mono.just(ClientResponse.create(HttpStatus.OK).build());
    }

    private static Jwt aJwt() {
        return Jwt.withTokenValue(TOKEN_VALUE)
                .header(ALGORITHM_HEADER, HS256)
                .subject(USER_ID)
                .build();
    }
}