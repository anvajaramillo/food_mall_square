package com.food.mall.square.domain.api;

import com.food.mall.square.domain.model.OrderModel;
import com.food.mall.square.domain.model.OrderStatus;
import com.food.mall.square.domain.model.PageModel;

public interface IOrderServicePort {

    OrderModel createOrder(OrderModel order);

    PageModel<OrderModel> getOrdersByRestaurantAndStatus(Long restaurantId, OrderStatus status, int page, int size);

    PageModel<OrderModel> markOrderAsInPreparation(Long orderId);

    void markOrderAsReady(Long orderId);

    void markOrderAsDelivered(Long orderId, String pin);

    void markOrderAsCancelled(Long orderId);
}