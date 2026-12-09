package com.food.mall.square.infrastructure.out.jpa.converter;

import com.food.mall.square.domain.model.OrderStatus;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class OrderStatusConverter implements AttributeConverter<OrderStatus, String> {

    // Java -> DB: PENDING -> "PENDIENTE"
    @Override
    public String convertToDatabaseColumn(OrderStatus status) {
        return status == null ? null : status.getKey();
    }

    // DB -> Java: "PENDIENTE" -> PENDING
    @Override
    public OrderStatus convertToEntityAttribute(String key) {
        return key == null ? null : OrderStatus.fromKey(key);
    }
}