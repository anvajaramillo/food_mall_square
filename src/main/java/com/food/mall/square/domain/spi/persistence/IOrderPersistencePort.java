package com.food.mall.square.domain.spi.persistence;

import com.food.mall.square.domain.model.OrderModel;

public interface IOrderPersistencePort {

    OrderModel createOrder(OrderModel order);

    boolean existsOrderInProgressByClientId(Long clientId);
}