package com.food.mall.square.domain.spi.webclient;

public interface INotificationWebClientPort {

    void sendNotification(String phoneNumber, String pin);
}
