package com.food.mall.square.application.handler;

import com.food.mall.square.application.dto.request.OrderRequestDto;
import com.food.mall.square.application.dto.response.OrderResponseDto;

public interface IOrderHandler {

    OrderResponseDto createOrder(OrderRequestDto order);
}