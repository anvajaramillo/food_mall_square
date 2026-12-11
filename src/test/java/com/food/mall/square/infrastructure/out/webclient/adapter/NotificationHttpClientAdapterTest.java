package com.food.mall.square.infrastructure.out.webclient.adapter;

import com.food.mall.square.infrastructure.out.webclient.dto.request.NotificationClientRequestDto;
import com.food.mall.square.infrastructure.out.webclient.exception.NotificationDeliveryException;
import com.food.mall.square.infrastructure.out.webclient.http.INotificationHttpClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.WebClientException;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeoutException;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class NotificationHttpClientAdapterTest {

    private static final String PHONE_NUMBER = "+573005698325";
    private static final String PIN = "0427";
    private static final String NOTIFICATION_NOT_SENT_MESSAGE = "No se pudo enviar el mensaje al cliente";
    private static final URI NOTIFICATIONS_URI = URI.create("http://localhost:8083/api/v1/notifications");

    @Mock
    private INotificationHttpClient notificationClient;
    @InjectMocks
    private NotificationHttpClientAdapter notificationHttpClientAdapter;

    @Captor
    private ArgumentCaptor<NotificationClientRequestDto> requestCaptor;

    @Test
    void sendNotificationShouldSendThePhoneNumberAndPinToTheMessagingService() {
        notificationHttpClientAdapter.sendNotification(PHONE_NUMBER, PIN);

        // the request body carries exactly the values received, without transformations
        verify(notificationClient).sendNotification(requestCaptor.capture());
        NotificationClientRequestDto sent = requestCaptor.getValue();
        assertEquals(PHONE_NUMBER, sent.phoneNumber());
        assertEquals(PIN, sent.pin());
    }

    @ParameterizedTest
    @MethodSource("messagingServiceFailures")
    void sendNotificationShouldWrapMessagingServiceFailuresInNotificationDeliveryException(WebClientException failure) {
        doThrow(failure).when(notificationClient).sendNotification(any());

        NotificationDeliveryException exception = assertThrows(NotificationDeliveryException.class,
                () -> notificationHttpClientAdapter.sendNotification(PHONE_NUMBER, PIN));

        assertEquals(NOTIFICATION_NOT_SENT_MESSAGE, exception.getMessage());
        // the original error is kept as the cause, so it shows up in the log
        assertSame(failure, exception.getCause());
    }

    // Error responses (401 without token, 400 invalid DTO, 503 SNS down) and request failures
    // (service down, connection refused, timeout)
    private static Stream<WebClientException> messagingServiceFailures() {
        return Stream.of(
                buildResponseException(HttpStatus.UNAUTHORIZED),
                buildResponseException(HttpStatus.BAD_REQUEST),
                buildResponseException(HttpStatus.SERVICE_UNAVAILABLE),
                new WebClientRequestException(new TimeoutException("timeout"),
                        HttpMethod.POST, NOTIFICATIONS_URI, new HttpHeaders()));
    }

    private static WebClientResponseException buildResponseException(HttpStatus status) {
        return WebClientResponseException.create(
                status, status.getReasonPhrase(), new HttpHeaders(), new byte[0], StandardCharsets.UTF_8, null);
    }
}
