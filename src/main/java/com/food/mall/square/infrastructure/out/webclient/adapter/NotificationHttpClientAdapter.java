package com.food.mall.square.infrastructure.out.webclient.adapter;

import com.food.mall.square.domain.spi.webclient.INotificationWebClientPort;
import com.food.mall.square.infrastructure.out.webclient.dto.request.NotificationClientRequestDto;
import com.food.mall.square.infrastructure.out.webclient.exception.NotificationDeliveryException;
import com.food.mall.square.infrastructure.out.webclient.http.INotificationHttpClient;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClientException;

@Component
@AllArgsConstructor
public class NotificationHttpClientAdapter implements INotificationWebClientPort {

    private static final String NOTIFICATION_NOT_SENT_MESSAGE = "No se pudo enviar el mensaje al cliente";

    private final INotificationHttpClient notificationClient;

    @Override
    public void sendNotification(String phoneNumber, String pin) {
        try {
            notificationClient.sendNotification(new NotificationClientRequestDto(phoneNumber, pin));
        } catch (WebClientException ex) {
            // covers error responses (4xx/5xx from food_mall_messages) and request failures
            // (service down, connection refused, timeout). Wrapped so the advisor does not
            // report it as a users-service failure.
            throw new NotificationDeliveryException(NOTIFICATION_NOT_SENT_MESSAGE, ex);
        }
    }
}
