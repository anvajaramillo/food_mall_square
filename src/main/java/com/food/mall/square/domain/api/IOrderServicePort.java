package com.food.mall.square.domain.api;

import com.food.mall.square.domain.model.OrderModel;
import com.food.mall.square.domain.model.OrderStatus;
import com.food.mall.square.domain.model.PageModel;

import java.util.List;

public interface IOrderServicePort {

    OrderModel createOrder(OrderModel order);

    PageModel<OrderModel> getOrdersByRestaurantAndStatus(Long restaurantId, OrderStatus status, int page, int size);
}