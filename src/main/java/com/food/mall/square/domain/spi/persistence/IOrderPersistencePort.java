package com.food.mall.square.domain.spi.persistence;

import com.food.mall.square.domain.model.OrderModel;
import com.food.mall.square.domain.model.OrderStatus;
import com.food.mall.square.domain.model.PageModel;

import java.util.List;

public interface IOrderPersistencePort {

    OrderModel createOrder(OrderModel order);

    boolean existsOrderInProgressByClientId(Long clientId);

    PageModel<OrderModel> getOrdersByRestaurantAndStatus(Long restaurantId, OrderStatus status, int page, int size);
}