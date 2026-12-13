package com.food.mall.square.domain.model.builder;

import com.food.mall.square.domain.model.OrderStatus;
import com.food.mall.square.domain.model.TraceModel;

import java.time.LocalDateTime;

public class TraceModelTestBuilder {

    public static final LocalDateTime INIT_AT = OrderModelTestBuilder.DATE_TIME;
    public static final LocalDateTime END_AT = LocalDateTime.of(2026, 12, 9, 13, 45, 30);

    private Long orderId = 1L;
    private Long restaurantId = 1L;
    private Long clientId = 3L;
    private Long ownerId = 2L;
    private Long employeeId = null;
    private String status = OrderStatus.PENDING.getKey();
    private LocalDateTime initAt = INIT_AT;
    private LocalDateTime endAt = null;

    private TraceModelTestBuilder() {
    }

    // trace of a new order: no chef and no end date yet
    public static TraceModelTestBuilder aTrace() {
        return new TraceModelTestBuilder();
    }

    // trace of a ready order: it has a chef and the end date is set when the order becomes READY
    public static TraceModelTestBuilder aReadyTrace() {
        return aTrace()
                .withEmployeeId(4L)
                .withStatus(OrderStatus.READY.getKey())
                .withEndAt(END_AT);
    }

    public TraceModelTestBuilder withOrderId(Long orderId) {
        this.orderId = orderId;
        return this;
    }

    public TraceModelTestBuilder withRestaurantId(Long restaurantId) {
        this.restaurantId = restaurantId;
        return this;
    }

    public TraceModelTestBuilder withClientId(Long clientId) {
        this.clientId = clientId;
        return this;
    }

    public TraceModelTestBuilder withOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        return this;
    }

    public TraceModelTestBuilder withEmployeeId(Long employeeId) {
        this.employeeId = employeeId;
        return this;
    }

    public TraceModelTestBuilder withStatus(String status) {
        this.status = status;
        return this;
    }

    public TraceModelTestBuilder withInitAt(LocalDateTime initAt) {
        this.initAt = initAt;
        return this;
    }

    public TraceModelTestBuilder withEndAt(LocalDateTime endAt) {
        this.endAt = endAt;
        return this;
    }

    public TraceModel build() {
        return TraceModel.builder()
                .orderId(orderId)
                .restaurantId(restaurantId)
                .clientId(clientId)
                .ownerId(ownerId)
                .employeeId(employeeId)
                .status(status)
                .initAt(initAt)
                .endAt(endAt)
                .build();
    }
}
