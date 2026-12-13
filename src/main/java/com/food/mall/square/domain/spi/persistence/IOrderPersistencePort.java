package com.food.mall.square.domain.spi.persistence;

import com.food.mall.square.domain.model.OrderModel;
import com.food.mall.square.domain.model.OrderStatus;
import com.food.mall.square.domain.model.PageModel;

public interface IOrderPersistencePort {

    OrderModel saveOrder(OrderModel order);

    boolean existsOrderInProgressByRestaurantIdAndClientId(Long restaurantId, Long clientId);

    PageModel<OrderModel> getOrdersByRestaurantAndStatus(Long restaurantId, OrderStatus status, int page, int size);

    OrderModel getOrderById(Long id);
}