package com.food.mall.square.application.handler;

import com.food.mall.square.application.dto.request.OrderRequestDto;
import com.food.mall.square.application.dto.response.OrderResponseDto;
import com.food.mall.square.application.dto.response.PageResponseDto;

import java.util.List;

public interface IOrderHandler {

    OrderResponseDto createOrder(OrderRequestDto order);

    PageResponseDto<OrderResponseDto> getOrdersByRestaurantAndStatus(Long restaurantId, String status, int page, int size);
}