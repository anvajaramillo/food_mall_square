package com.food.mall.square.infrastructure.out.webclient.dto.request;

public record NotificationClientRequestDto(
        String phoneNumber,
        String pin
) {}
