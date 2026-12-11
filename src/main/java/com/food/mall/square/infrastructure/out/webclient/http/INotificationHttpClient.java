package com.food.mall.square.infrastructure.out.webclient.http;

import com.food.mall.square.infrastructure.out.webclient.dto.request.NotificationClientRequestDto;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

@HttpExchange("/api/v1/notifications")
public interface INotificationHttpClient {

    @PostExchange
    void sendNotification(@RequestBody NotificationClientRequestDto notification);
}
