package com.food.mall.square.application.handler.impl;

import com.food.mall.square.application.dto.request.OrderDeliveryRequestDto;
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

    @Override
    public PageResponseDto<OrderResponseDto> markOrderAsInPreparation(Long orderId) {
        // the response is the first page of the restaurant's orders in preparation
        return orderDtoMapper.toPageResponse(orderService.markOrderAsInPreparation(orderId), orderDtoMapper::toResponseList);
    }

    @Override
    public void markOrderAsReady(Long orderId) {
        orderService.markOrderAsReady(orderId);
    }

    @Override
    public void markOrderAsDelivered(Long orderId, OrderDeliveryRequestDto delivery) {
        orderService.markOrderAsDelivered(orderId, delivery.pin());
    }

    @Override
    public void markOrderAsCancelled(Long orderId) {
        orderService.markOrderAsCancelled(orderId);
    }
}