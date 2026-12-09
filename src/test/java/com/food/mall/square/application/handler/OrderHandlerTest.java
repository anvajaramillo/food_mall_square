package com.food.mall.square.application.handler;

import com.food.mall.square.application.dto.builder.request.OrderRequestDtoTestBuilder;
import com.food.mall.square.application.dto.builder.response.OrderResponseDtoTestBuilder;
import com.food.mall.square.application.dto.request.OrderRequestDto;
import com.food.mall.square.application.dto.response.OrderResponseDto;
import com.food.mall.square.application.handler.impl.OrderHandler;
import com.food.mall.square.application.mapper.IOrderDtoMapper;
import com.food.mall.square.domain.api.IOrderServicePort;
import com.food.mall.square.domain.exception.OrderInProgressException;
import com.food.mall.square.domain.model.OrderModel;
import com.food.mall.square.domain.model.builder.OrderModelTestBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderHandlerTest {

    @Mock
    private IOrderServicePort orderService;
    @Mock
    private IOrderDtoMapper orderDtoMapper;
    @InjectMocks
    private OrderHandler orderHandler;

    private static final OrderRequestDto request = OrderRequestDtoTestBuilder.anOrderRequest().build();
    private static final OrderModel mappedOrder = OrderModelTestBuilder.aRequestedOrder().build();
    private static final OrderModel createdOrder = OrderModelTestBuilder.anOrder().build();
    private static final OrderResponseDto response = OrderResponseDtoTestBuilder.anOrderResponse().build();

    @Test
    void createOrderShouldMapRequestCallServiceAndReturnResponse() {
        when(orderDtoMapper.toModel(request)).thenReturn(mappedOrder);
        when(orderService.createOrder(mappedOrder)).thenReturn(createdOrder);
        when(orderDtoMapper.toResponse(createdOrder)).thenReturn(response);

        OrderResponseDto result = orderHandler.createOrder(request);

        assertSame(response, result);

        // Verifies the flow: request -> model -> service -> response
        InOrder order = inOrder(orderDtoMapper, orderService);
        order.verify(orderDtoMapper).toModel(request);
        order.verify(orderService).createOrder(mappedOrder);
        order.verify(orderDtoMapper).toResponse(createdOrder);
    }

    @Test
    void createOrderShouldPropagateExceptionAndNotMapResponse() {
        OrderInProgressException inProgress = new OrderInProgressException("Ya tienes un pedido en proceso");
        when(orderDtoMapper.toModel(request)).thenReturn(mappedOrder);
        when(orderService.createOrder(mappedOrder)).thenThrow(inProgress);

        OrderInProgressException thrown = assertThrows(OrderInProgressException.class,
                () -> orderHandler.createOrder(request));

        assertSame(inProgress, thrown);
        // toResponse is overloaded (order and order line), so the type is explicit
        verify(orderDtoMapper, never()).toResponse(any(OrderModel.class));
    }
}