package com.food.mall.square.domain.api;

import com.food.mall.square.domain.model.OrderModel;

public interface IOrderServicePort {

    OrderModel createOrder(OrderModel order);
}