package com.food.mall.square.application.handler;

import com.food.mall.square.application.dto.request.OrderDeliveryRequestDto;
import com.food.mall.square.application.dto.request.OrderRequestDto;
import com.food.mall.square.application.dto.response.OrderResponseDto;
import com.food.mall.square.application.dto.response.PageResponseDto;

public interface IOrderHandler {

    OrderResponseDto createOrder(OrderRequestDto order);

    PageResponseDto<OrderResponseDto> getOrdersByRestaurantAndStatus(Long restaurantId, String status, int page, int size);

    PageResponseDto<OrderResponseDto> markOrderAsInPreparation(Long orderId);

    void markOrderAsReady(Long orderId);

    void markOrderAsDelivered(Long orderId, OrderDeliveryRequestDto delivery);

    void markOrderAsCancelled(Long orderId);
}