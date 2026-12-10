package com.food.mall.square.application.handler.impl;

import com.food.mall.square.application.dto.request.OrderRequestDto;
import com.food.mall.square.application.dto.response.OrderResponseDto;
import com.food.mall.square.application.dto.response.PageResponseDto;
import com.food.mall.square.application.handler.IOrderHandler;
import com.food.mall.square.application.mapper.IOrderDtoMapper;
import com.food.mall.square.domain.api.IOrderServicePort;
import com.food.mall.square.domain.model.OrderModel;
import com.food.mall.square.domain.model.OrderStatus;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@AllArgsConstructor
public class OrderHandler implements IOrderHandler {

    private final IOrderServicePort orderService;
    private final IOrderDtoMapper orderDtoMapper;

    @Override
    public OrderResponseDto createOrder(OrderRequestDto order) {
        OrderModel createdOrder = orderService.createOrder(orderDtoMapper.toModel(order));
        return orderDtoMapper.toResponse(createdOrder);
    }

    @Override
    public PageResponseDto<OrderResponseDto> getOrdersByRestaurantAndStatus(Long restaurantId, String status,
                                                                            int page, int size) {
        OrderStatus orderStatus = OrderStatus.fromKey(status);
        return orderDtoMapper.toPageResponse(
                orderService.getOrdersByRestaurantAndStatus(restaurantId, orderStatus, page, size),
                orderDtoMapper::toResponseList);
    }
}