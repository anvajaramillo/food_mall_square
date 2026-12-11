package com.food.mall.square.infrastructure.configuration;

import com.food.mall.square.infrastructure.out.webclient.dto.request.NotificationClientRequestDto;
import com.food.mall.square.infrastructure.out.webclient.http.INotificationHttpClient;
import com.food.mall.square.infrastructure.out.webclient.http.IUserHttpClient;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.util.context.Context;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class HttpClientConfigTest {

    private static final String USERS_BASE_URL = "http://localhost:8081";
    private static final String MESSAGES_BASE_URL = "http://localhost:8083";
    private static final Long USER_ID = 7L;
    private static final String USER_URL = USERS_BASE_URL + "/api/v1/users/" + USER_ID;
    private static final String NOTIFICATIONS_URL = MESSAGES_BASE_URL + "/api/v1/notifications";
    private static final String USER_JSON = "{\"id\":" + USER_ID + "}";
    private static final NotificationClientRequestDto NOTIFICATION =
            new NotificationClientRequestDto("+573005698325", "0427");
    private static final String TOKEN_VALUE = "header.payload.signature";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String ALGORITHM_HEADER = "alg";
    private static final String HS256 = "HS256";
    // key where Spring Security copies the current authentication for WebClient filters
    private static final String SECURITY_CONTEXT_ATTRIBUTES = "org.springframework.security.SECURITY_CONTEXT_ATTRIBUTES";

    private final HttpClientConfig httpClientConfig = new HttpClientConfig();
    private final AtomicReference<ClientRequest> sentRequest = new AtomicReference<>();

    // ---------- Users client ----------

    @Test
    void userClientShouldCallTheUsersServiceForwardingTheBearerToken() {
        IUserHttpClient userClient = httpClientConfig.userClient(
                fakeServer(authenticatedContext(), userResponse()), USERS_BASE_URL);

        userClient.findUserById(USER_ID);

        assertEquals(HttpMethod.GET, sentRequest.get().method());
        assertEquals(USER_URL, sentRequest.get().url().toString());
        assertEquals(BEARER_PREFIX + TOKEN_VALUE, sentRequest.get().headers().getFirst(HttpHeaders.AUTHORIZATION));
    }

    @Test
    void userClientShouldNotAddAuthorizationHeaderWithoutAuthentication() {
        IUserHttpClient userClient = httpClientConfig.userClient(
                fakeServer(Context.empty(), userResponse()), USERS_BASE_URL);

        userClient.findUserById(USER_ID);

        assertFalse(sentRequest.get().headers().containsHeader(HttpHeaders.AUTHORIZATION));
    }

    // ---------- Notification client ----------

    @Test
    void notificationClientShouldPostToTheMessagingServiceForwardingTheBearerToken() {
        INotificationHttpClient notificationClient = httpClientConfig.notificationClient(
                fakeServer(authenticatedContext(), noContentResponse()), MESSAGES_BASE_URL);

        notificationClient.sendNotification(NOTIFICATION);

        assertEquals(HttpMethod.POST, sentRequest.get().method());
        assertEquals(NOTIFICATIONS_URL, sentRequest.get().url().toString());
        assertEquals(BEARER_PREFIX + TOKEN_VALUE, sentRequest.get().headers().getFirst(HttpHeaders.AUTHORIZATION));
    }

    @Test
    void notificationClientShouldNotAddAuthorizationHeaderWithoutAuthentication() {
        INotificationHttpClient notificationClient = httpClientConfig.notificationClient(
                fakeServer(Context.empty(), noContentResponse()), MESSAGES_BASE_URL);

        notificationClient.sendNotification(NOTIFICATION);

        assertFalse(sentRequest.get().headers().containsHeader(HttpHeaders.AUTHORIZATION));
    }

    // ---------- Helpers ----------

    // Builder whose requests never reach the network: the exchange function stores the request
    // and answers with the given response. The first filter adds the Reactor context that Spring
    // Security fills in a real request, so the bearer filter added by the config can read it.
    private WebClient.Builder fakeServer(Context context, ClientResponse response) {
        ExchangeFilterFunction withContext = (request, next) -> next.exchange(request).contextWrite(context);
        return WebClient.builder()
                .filter(withContext)
                .exchangeFunction(request -> {
                    sentRequest.set(request);
                    return Mono.just(response);
                });
    }

    private static Context authenticatedContext() {
        Authentication authentication = new JwtAuthenticationToken(aJwt());
        return Context.of(SECURITY_CONTEXT_ATTRIBUTES, Map.of(Authentication.class, authentication));
    }

    private static ClientResponse userResponse() {
        return ClientResponse.create(HttpStatus.OK)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(USER_JSON)
                .build();
    }

    // food_mall_messages answers 204 without body
    private static ClientResponse noContentResponse() {
        return ClientResponse.create(HttpStatus.NO_CONTENT).build();
    }

    private static Jwt aJwt() {
        return Jwt.withTokenValue(TOKEN_VALUE)
                .header(ALGORITHM_HEADER, HS256)
                .subject(String.valueOf(USER_ID))
                .build();
    }
}
 