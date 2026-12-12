package com.food.mall.square.domain.model.builder;

import com.food.mall.square.domain.model.OrderModel;
import com.food.mall.square.domain.model.OrderStatus;
import com.food.mall.square.domain.model.TraceModel;

import java.time.LocalDateTime;

public class TraceModelBuilder {

    private Long orderId;
    private Long restaurantId;
    private Long clientId;
    private Long ownerId;
    private Long employeeId;
    private String status;
    private LocalDateTime initAt;
    private LocalDateTime endAt;

    private TraceModelBuilder() {
    }

    public static TraceModel aTrace(OrderModel order, Long ownerId, LocalDateTime endAt) {
        return new TraceModelBuilder()
                .withOrder(order)
                .withOwnerId(ownerId)
                .withEndAt(endAt).build();
    }

    TraceModelBuilder withOrder(OrderModel order) {
        this.orderId = order.getId();
        this.restaurantId = order.getRestaurantId();
        this.clientId = order.getClientId();
        this.employeeId = order.getChefId();
        this.status = order.getStatus().getKey();
        this.initAt = order.getDateTime();
        return this;
    }

    TraceModelBuilder withOwnerId(Long ownerId){
        this.ownerId = ownerId;
        return this;
    }

    TraceModelBuilder withEndAt(LocalDateTime endAt) {
        this.endAt = endAt;
        return this;
    }

    TraceModel build() {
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
