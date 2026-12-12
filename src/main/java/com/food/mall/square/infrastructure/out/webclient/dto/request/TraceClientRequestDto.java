package com.food.mall.square.infrastructure.out.webclient.dto.request;

public record TraceClientRequestDto(
        Long orderId,
        Long restaurantId,
        Long clientId,
        Long ownerId,
        Long employeeId,
        String status,
        String initAt,
        String endAt
) {}