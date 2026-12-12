package com.food.mall.square.infrastructure.configuration;

import com.food.mall.square.infrastructure.out.webclient.dto.request.NotificationClientRequestDto;
import com.food.mall.square.infrastructure.out.webclient.dto.request.TraceClientRequestDto;
import com.food.mall.square.infrastructure.out.webclient.http.INotificationHttpClient;
import com.food.mall.square.infrastructure.out.webclient.http.ITraceHttpClient;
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
import org.springframework.web.reactive.function.client.WebClientRequestException;
import reactor.util.context.Context;

import java.io.IOException;
import java.net.ServerSocket;
import java.time.Duration;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HttpClientConfigTest {

    private static final String USERS_BASE_URL = "http://localhost:8081";
    private static final String MESSAGES_BASE_URL = "http://localhost:8083";
    private static final String TRACEABILITY_BASE_URL = "http://localhost:8084";
    private static final String TRACES_URL = TRACEABILITY_BASE_URL + "/api/v1/traces";
    private static final TraceClientRequestDto TRACE = new TraceClientRequestDto(1L, 1L, 3L, 2L, null, "PENDING",
            "2026-12-09T13:00:15.000000000-05:00[America/Bogota]", null);
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(5);
    // short timeout so the timeout test finishes fast
    private static final Duration SHORT_READ_TIMEOUT = Duration.ofMillis(300);
    private static final long MAX_WAIT_MILLIS = 3_000;
    private static final String LOCALHOST_URL = "http://localhost:";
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

    private final HttpClientConfig httpClientConfig = new HttpClientConfig(CONNECT_TIMEOUT, READ_TIMEOUT);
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

    // ---------- Trace client ----------

    @Test
    void traceClientShouldPostToTheTraceabilityServiceForwardingTheBearerToken() {
        ITraceHttpClient traceClient = httpClientConfig.traceClient(
                fakeServer(authenticatedContext(), noContentResponse()), TRACEABILITY_BASE_URL);

        traceClient.sendTrace(TRACE);

        assertEquals(HttpMethod.POST, sentRequest.get().method());
        assertEquals(TRACES_URL, sentRequest.get().url().toString());
        assertEquals(BEARER_PREFIX + TOKEN_VALUE, sentRequest.get().headers().getFirst(HttpHeaders.AUTHORIZATION));
    }

    @Test
    void traceClientShouldNotAddAuthorizationHeaderWithoutAuthentication() {
        ITraceHttpClient traceClient = httpClientConfig.traceClient(
                fakeServer(Context.empty(), noContentResponse()), TRACEABILITY_BASE_URL);

        traceClient.sendTrace(TRACE);

        assertFalse(sentRequest.get().headers().containsHeader(HttpHeaders.AUTHORIZATION));
    }

    // ---------- Timeouts ----------

    // real network: a server that accepts the connection but never answers
    @Test
    void clientsShouldFailWhenTheServiceDoesNotAnswerWithinTheReadTimeout() throws IOException {
        HttpClientConfig shortTimeoutConfig = new HttpClientConfig(CONNECT_TIMEOUT, SHORT_READ_TIMEOUT);
        try (ServerSocket silentServer = new ServerSocket(0)) {
            ITraceHttpClient traceClient = shortTimeoutConfig.traceClient(
                    WebClient.builder(), LOCALHOST_URL + silentServer.getLocalPort());
            long start = System.currentTimeMillis();

            assertThrows(WebClientRequestException.class, () -> traceClient.sendTrace(TRACE));

            assertTrue(System.currentTimeMillis() - start < MAX_WAIT_MILLIS);
        }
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
 