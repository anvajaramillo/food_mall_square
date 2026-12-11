package com.food.mall.square.application.dto.builder.request;

import com.food.mall.square.application.dto.request.OrderDeliveryRequestDto;

public class OrderDeliveryRequestDtoTestBuilder {

    public static final String PIN = "0427";

    private String pin = PIN;

    private OrderDeliveryRequestDtoTestBuilder() {
    }

    // Valid delivery: a 4-digit PIN
    public static OrderDeliveryRequestDtoTestBuilder aDeliveryRequest() {
        return new OrderDeliveryRequestDtoTestBuilder();
    }

    public OrderDeliveryRequestDtoTestBuilder withPin(String pin) {
        this.pin = pin;
        return this;
    }

    public OrderDeliveryRequestDto build() {
        return new OrderDeliveryRequestDto(pin);
    }

    // A null PIN is omitted, as a real client would do
    public String toJson() {
        return pin == null ? "{}" : "{\"pin\": \"" + pin + "\"}";
    }
}