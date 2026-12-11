package com.food.mall.square.application.handler;

import com.food.mall.square.application.dto.builder.request.OrderDeliveryRequestDtoTestBuilder;
import com.food.mall.square.application.dto.builder.request.OrderRequestDtoTestBuilder;
import com.food.mall.square.application.dto.builder.response.OrderResponseDtoTestBuilder;
import com.food.mall.square.application.dto.request.OrderDeliveryRequestDto;
import com.food.mall.square.application.dto.request.OrderRequestDto;
import com.food.mall.square.application.dto.response.OrderResponseDto;
import com.food.mall.square.application.dto.response.PageResponseDto;
import com.food.mall.square.application.handler.impl.OrderHandler;
import com.food.mall.square.application.mapper.IOrderDtoMapper;
import com.food.mall.square.domain.api.IOrderServicePort;
import com.food.mall.square.domain.exception.NotOrderOwnerException;
import com.food.mall.square.domain.exception.InvalidPinException;
import com.food.mall.square.domain.exception.NoRestaurantEmployeeException;
import com.food.mall.square.domain.exception.OrderInProgressException;
import com.food.mall.square.domain.model.OrderModel;
import com.food.mall.square.domain.model.OrderStatus;
import com.food.mall.square.domain.model.PageModel;
import com.food.mall.square.domain.model.builder.OrderModelTestBuilder;
import com.food.mall.square.infrastructure.out.jpa.exception.OrderNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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

    private static final Long RESTAURANT_ID = 15L;
    private static final Long ORDER_ID = 1L;
    private static final OrderDeliveryRequestDto delivery = OrderDeliveryRequestDtoTestBuilder.aDeliveryRequest().build();
    private static final String PIN = OrderDeliveryRequestDtoTestBuilder.PIN;
    private static final int PAGE = 1;
    private static final int SIZE = 10;
    private static final String UNKNOWN_STATUS = "FOO";
    private static final String NO_RESTAURANT_EMPLOYEE_MESSAGE = "No perteneces a este restaurante";
    private static final List<OrderModel> orders = List.of(OrderModelTestBuilder.anOrder().build());
    private static final PageModel<OrderModel> ordersPage = PageModel.of(orders, PAGE, SIZE, false);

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

    // ---------- Orders by restaurant and status ----------

    @ParameterizedTest
    @EnumSource(OrderStatus.class)
    void getOrdersShouldConvertStatusKeyCallServiceAndReturnPage(OrderStatus status) {
        when(orderService.getOrdersByRestaurantAndStatus(RESTAURANT_ID, status, PAGE, SIZE)).thenReturn(ordersPage);
        // toPageResponse is a default method: the mock must run the real code to copy the pagination info
        when(orderDtoMapper.toPageResponse(any(), any())).thenCallRealMethod();
        when(orderDtoMapper.toResponseList(orders)).thenReturn(List.of(response));

        PageResponseDto<OrderResponseDto> result =
                orderHandler.getOrdersByRestaurantAndStatus(RESTAURANT_ID, status.getKey(), PAGE, SIZE);

        assertEquals(List.of(response), result.content());
        assertEquals(PAGE, result.page());
        assertEquals(SIZE, result.size());
        assertEquals(orders.size(), result.numberOfElements());
        assertTrue(result.first());
        assertTrue(result.last());
        verify(orderService).getOrdersByRestaurantAndStatus(RESTAURANT_ID, status, PAGE, SIZE);
    }

    @Test
    void getOrdersShouldAcceptTheStatusKeyInAnyCase() {
        when(orderService.getOrdersByRestaurantAndStatus(RESTAURANT_ID, OrderStatus.PENDING, PAGE, SIZE))
                .thenReturn(ordersPage);
        when(orderDtoMapper.toPageResponse(any(), any())).thenCallRealMethod();
        when(orderDtoMapper.toResponseList(orders)).thenReturn(List.of(response));

        orderHandler.getOrdersByRestaurantAndStatus(
                RESTAURANT_ID, OrderStatus.PENDING.getKey().toLowerCase(), PAGE, SIZE);

        verify(orderService).getOrdersByRestaurantAndStatus(RESTAURANT_ID, OrderStatus.PENDING, PAGE, SIZE);
    }

    @Test
    void getOrdersShouldThrowWhenStatusIsUnknownWithoutCallingService() {
        assertThrows(IllegalArgumentException.class,
                () -> orderHandler.getOrdersByRestaurantAndStatus(RESTAURANT_ID, UNKNOWN_STATUS, PAGE, SIZE));

        verify(orderService, never()).getOrdersByRestaurantAndStatus(anyLong(), any(), anyInt(), anyInt());
    }

    @Test
    void getOrdersShouldPropagateExceptionAndNotMapResponse() {
        NoRestaurantEmployeeException notEmployee = new NoRestaurantEmployeeException(NO_RESTAURANT_EMPLOYEE_MESSAGE);
        when(orderService.getOrdersByRestaurantAndStatus(RESTAURANT_ID, OrderStatus.PENDING, PAGE, SIZE))
                .thenThrow(notEmployee);

        NoRestaurantEmployeeException thrown = assertThrowsExactly(NoRestaurantEmployeeException.class,
                () -> orderHandler.getOrdersByRestaurantAndStatus(
                        RESTAURANT_ID, OrderStatus.PENDING.getKey(), PAGE, SIZE));

        assertSame(notEmployee, thrown);
        verify(orderDtoMapper, never()).toPageResponse(any(), any());
    }

    // ---------- Assign chef ----------

    @Test
    void markOrderAsInPreparationShouldCallServiceAndReturnThePageOfOrdersInPreparation() {
        when(orderService.markOrderAsInPreparation(ORDER_ID)).thenReturn(ordersPage);
        // toPageResponse is a default method: the mock must run the real code to copy the pagination info
        when(orderDtoMapper.toPageResponse(any(), any())).thenCallRealMethod();
        when(orderDtoMapper.toResponseList(orders)).thenReturn(List.of(response));

        PageResponseDto<OrderResponseDto> result = orderHandler.markOrderAsInPreparation(ORDER_ID);

        assertEquals(List.of(response), result.content());
        assertEquals(PAGE, result.page());
        assertEquals(SIZE, result.size());
        verify(orderService).markOrderAsInPreparation(ORDER_ID);
    }

    @Test
    void markOrderAsInPreparationShouldPropagateExceptionAndNotMapResponse() {
        OrderNotFoundException notFound = new OrderNotFoundException("El pedido no existe");
        when(orderService.markOrderAsInPreparation(ORDER_ID)).thenThrow(notFound);

        OrderNotFoundException thrown = assertThrows(OrderNotFoundException.class,
                () -> orderHandler.markOrderAsInPreparation(ORDER_ID));

        assertSame(notFound, thrown);
        verify(orderDtoMapper, never()).toPageResponse(any(), any());
    }

    // ---------- Mark as ready ----------

    @Test
    void markOrderAsReadyShouldDelegateToTheServiceWithoutMappingAnything() {
        orderHandler.markOrderAsReady(ORDER_ID);

        verify(orderService).markOrderAsReady(ORDER_ID);
        // the endpoint answers 204, so there is no response to map
        verifyNoInteractions(orderDtoMapper);
    }

    @Test
    void markOrderAsReadyShouldPropagateExceptionFromTheService() {
        OrderNotFoundException notFound = new OrderNotFoundException("El pedido no existe");
        doThrow(notFound).when(orderService).markOrderAsReady(ORDER_ID);

        OrderNotFoundException thrown = assertThrows(OrderNotFoundException.class,
                () -> orderHandler.markOrderAsReady(ORDER_ID));

        assertSame(notFound, thrown);
        verifyNoInteractions(orderDtoMapper);
    }

    // ---------- Mark as delivered ----------

    @Test
    void markOrderAsDeliveredShouldSendThePinOfTheRequestToTheService() {
        orderHandler.markOrderAsDelivered(ORDER_ID, delivery);

        verify(orderService).markOrderAsDelivered(ORDER_ID, PIN);
        // the endpoint answers 204, so there is no response to map
        verifyNoInteractions(orderDtoMapper);
    }

    @Test
    void markOrderAsDeliveredShouldPropagateExceptionFromTheService() {
        InvalidPinException invalidPin = new InvalidPinException("El PIN ingresado no es válido");
        doThrow(invalidPin).when(orderService).markOrderAsDelivered(ORDER_ID, PIN);

        InvalidPinException thrown = assertThrows(InvalidPinException.class,
                () -> orderHandler.markOrderAsDelivered(ORDER_ID, delivery));

        assertSame(invalidPin, thrown);
        verifyNoInteractions(orderDtoMapper);
    }

    // ---------- Cancel order ----------

    @Test
    void markOrderAsCancelledShouldDelegateToTheServiceWithoutMappingAnything() {
        orderHandler.markOrderAsCancelled(ORDER_ID);

        verify(orderService).markOrderAsCancelled(ORDER_ID);
        verifyNoInteractions(orderDtoMapper);
    }

    @Test
    void markOrderAsCancelledShouldPropagateExceptionFromTheService() {
        NotOrderOwnerException notOwner = new NotOrderOwnerException("No puedes cancelar un pedido que no es tuyo");
        doThrow(notOwner).when(orderService).markOrderAsCancelled(ORDER_ID);

        NotOrderOwnerException thrown = assertThrows(NotOrderOwnerException.class,
                () -> orderHandler.markOrderAsCancelled(ORDER_ID));

        assertSame(notOwner, thrown);
        verifyNoInteractions(orderDtoMapper);
    }
}
