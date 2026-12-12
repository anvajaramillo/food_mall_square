package com.food.mall.square.domain.model;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class TraceModel {

    private Long orderId;
    private Long restaurantId;
    private Long clientId;
    private Long ownerId;
    // the chef of the order; null until an employee takes it
    private Long employeeId;
    private OrderStatus status;
    // creation date of the order
    private LocalDateTime initAt;
    // only when the order reaches a final status (DELIVERED or CANCELLED)
    private LocalDateTime endAt;
}