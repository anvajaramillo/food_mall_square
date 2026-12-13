package com.food.mall.square.domain.usecase;

import com.food.mall.square.domain.api.IDishServicePort;
import com.food.mall.square.domain.api.IRestaurantServicePort;
import com.food.mall.square.domain.commonutil.DateUtil;
import com.food.mall.square.domain.commonutil.NotificationGenerator;
import com.food.mall.square.domain.commonutil.TraceGenerator;
import com.food.mall.square.domain.exception.DishNotFoundInRestaurantException;
import com.food.mall.square.domain.exception.InvalidOrderStatusTransitionException;
import com.food.mall.square.domain.exception.InvalidPinException;
import com.food.mall.square.domain.exception.NoRestaurantEmployeeException;
import com.food.mall.square.domain.exception.NotOrderOwnerException;
import com.food.mall.square.domain.exception.OrderInProgressException;
import com.food.mall.square.domain.model.DishModel;
import com.food.mall.square.domain.model.OrderDishModel;
import com.food.mall.square.domain.model.OrderModel;
import com.food.mall.square.domain.model.OrderStatus;
import com.food.mall.square.domain.model.PageModel;
import com.food.mall.square.domain.model.RestaurantModel;
import com.food.mall.square.domain.model.builder.OrderDishModelTestBuilder;
import com.food.mall.square.domain.model.builder.OrderModelTestBuilder;
import com.food.mall.square.domain.model.builder.RestaurantModelTestBuilder;
import com.food.mall.square.domain.spi.persistence.IOrderPersistencePort;
import com.food.mall.square.domain.spi.security.IAuthenticatedUserPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderUseCaseTest {

    private static final Long CLIENT_ID = 3L;
    private static final Long DISH_ID = 1L;
    private static final Long SECOND_DISH_ID = 5L;
    private static final String ORDER_IN_PROGRESS_MESSAGE = "Ya tienes un pedido en proceso";
    private static final String DISH_NOT_FOUND_IN_RESTAURANT_MESSAGE =
            "Uno o más platos no existen o no pertenecen a este restaurante";
    private static final Long EMPLOYEE_ID = 4L;
    private static final Long ORDER_ID = 1L;
    private static final String INVALID_STATUS_TRANSITION_MESSAGE = "El pedido está en estado %s y no puede pasar a %s";
    // the assignment always answers with the first page of 10 orders in preparation
    private static final int ASSIGNED_PAGE = 1;
    private static final int ASSIGNED_SIZE = 10;
    private static final Long RESTAURANT_ID = 15L;
    private static final OrderStatus STATUS = OrderStatus.PENDING;
    private static final int PAGE = 1;
    private static final int SIZE = 10;
    private static final String NO_RESTAURANT_EMPLOYEE_MESSAGE = "No perteneces a este restaurante";
    private static final String PIN = "0427";
    private static final String INVALID_PIN_MESSAGE = "El PIN ingresado no es válido";
    private static final Long OTHER_CLIENT_ID = 8L;
    private static final String NOT_ORDER_OWNER_MESSAGE = "No puedes cancelar un pedido que no es tuyo";
    private static final String ORDER_NOT_CANCELLABLE_MESSAGE =
            "Lo sentimos, tu pedido ya está en preparación y no puede cancelarse";

    // Date returned by the mocked DateUtil: predictable in every run
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 9, 13, 0, 15);

    @Mock
    private IOrderPersistencePort orderPersistence;
    @Mock
    private IDishServicePort dishService;
    @Mock
    private IRestaurantServicePort restaurantService;
    @Mock
    private IAuthenticatedUserPort authenticatedUser;
    @Mock
    private NotificationGenerator notificationGenerator;
    @Mock
    private TraceGenerator traceGenerator;
    @Mock
    private DateUtil dateUtil;
    @InjectMocks
    private OrderUseCase orderUseCase;

    // The use case mutates the order, so each test gets fresh instances
    private final RestaurantModel restaurant = RestaurantModelTestBuilder.aRestaurant().build();
    private final OrderModel requestedOrder = OrderModelTestBuilder.aRequestedOrder().build();
    private final OrderModel savedOrder = OrderModelTestBuilder.anOrder().build();
    private final OrderModel twoDishesOrder = OrderModelTestBuilder.aRequestedOrder()
            .withDishes(List.of(
                    OrderDishModelTestBuilder.aRequestedOrderDish().build(),
                    OrderDishModelTestBuilder.aRequestedOrderDish()
                            .withDish(DishModel.builder().id(SECOND_DISH_ID).build())
                            .withQuantity(1)
                            .build()))
            .build();

    // ---------- Create order ----------

    @Test
    void createOrderShouldCompleteOrderAndPersistIt() {
        givenValidOrder();
        when(orderPersistence.saveOrder(any(OrderModel.class))).thenReturn(savedOrder);

        OrderModel result = orderUseCase.createOrder(requestedOrder);

        assertSame(savedOrder, result);

        ArgumentCaptor<OrderModel> captor = ArgumentCaptor.forClass(OrderModel.class);
        verify(orderPersistence).saveOrder(captor.capture());
        OrderModel persisted = captor.getValue();
        assertEquals(CLIENT_ID, persisted.getClientId());
        assertEquals(restaurant.getId(), persisted.getRestaurantId());
        assertEquals(OrderStatus.PENDING, persisted.getStatus());
        assertEquals(NOW, persisted.getDateTime());
        assertNull(persisted.getChefId());
        assertThat(persisted.getDishes())
                .extracting(orderDish -> orderDish.getDish().getId(), OrderDishModel::getQuantity)
                .containsExactly(tuple(DISH_ID, OrderDishModelTestBuilder.anOrderDish().build().getQuantity()));
    }

    @Test
    void createOrderShouldRunValidationsInOrderBeforePersisting() {
        givenValidOrder();
        when(orderPersistence.saveOrder(any(OrderModel.class))).thenReturn(savedOrder);

        orderUseCase.createOrder(requestedOrder);

        // restaurant, then dishes, then the client's order in progress, then persist and finally trace
        InOrder order = inOrder(authenticatedUser, orderPersistence, restaurantService, dishService, traceGenerator);
        order.verify(authenticatedUser).getAuthenticatedUserId();
        order.verify(restaurantService).getRestaurantById(restaurant.getId());
        order.verify(dishService).getActiveDishIdsByIdsAndRestaurant(List.of(DISH_ID), restaurant.getId());
        order.verify(orderPersistence).existsOrderInProgressByRestaurantIdAndClientId(restaurant.getId(), CLIENT_ID);
        order.verify(orderPersistence).saveOrder(any(OrderModel.class));
        // the trace receives the order returned by persistence, not the requested one
        order.verify(traceGenerator).sendTrace(savedOrder);
    }

    // ---------- Order in progress ----------

    @Test
    void createOrderShouldThrowOrderInProgressExceptionWhenClientHasAnOrderInProgress() {
        givenValidDishes();
        when(orderPersistence.existsOrderInProgressByRestaurantIdAndClientId(restaurant.getId(), CLIENT_ID)).thenReturn(true);

        OrderInProgressException exception = assertThrows(OrderInProgressException.class,
                () -> orderUseCase.createOrder(requestedOrder));

        assertEquals(ORDER_IN_PROGRESS_MESSAGE, exception.getMessage());
        verify(orderPersistence, never()).saveOrder(any());
        // nothing was saved, so there is nothing to trace
        verifyNoInteractions(traceGenerator);
    }

    // ---------- Restaurant ----------

    @Test
    void createOrderShouldPropagateExceptionWhenRestaurantDoesNotExist() {
        RuntimeException notFound = new RuntimeException("restaurant not found");
        when(authenticatedUser.getAuthenticatedUserId()).thenReturn(CLIENT_ID);
        when(restaurantService.getRestaurantById(restaurant.getId())).thenThrow(notFound);

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> orderUseCase.createOrder(requestedOrder));

        assertSame(notFound, thrown);
        verifyNoInteractions(dishService, orderPersistence, traceGenerator);
    }

    // ---------- Dishes ----------

    @Test
    void createOrderShouldThrowWhenSomeDishIsNotAvailableInTheRestaurant() {
        // two dishes requested, only one is valid (missing, inactive or from another restaurant)
        givenRestaurantExists();
        when(dishService.getActiveDishIdsByIdsAndRestaurant(List.of(DISH_ID, SECOND_DISH_ID), restaurant.getId()))
                .thenReturn(List.of(DISH_ID));

        DishNotFoundInRestaurantException exception = assertThrows(DishNotFoundInRestaurantException.class,
                () -> orderUseCase.createOrder(twoDishesOrder));

        assertEquals(DISH_NOT_FOUND_IN_RESTAURANT_MESSAGE, exception.getMessage());
        verifyNoInteractions(orderPersistence, traceGenerator);
    }

    // ---------- Orders by restaurant and status ----------

    @Test
    void getOrdersShouldReturnPersistencePageWhenEmployeeBelongsToTheRestaurant() {
        PageModel<OrderModel> page = PageModel.of(List.of(savedOrder), PAGE, SIZE, false);
        givenEmployeeOfRestaurant(true);
        when(orderPersistence.getOrdersByRestaurantAndStatus(RESTAURANT_ID, STATUS, PAGE, SIZE)).thenReturn(page);

        PageModel<OrderModel> result = orderUseCase.getOrdersByRestaurantAndStatus(RESTAURANT_ID, STATUS, PAGE, SIZE);

        InOrder order = inOrder(authenticatedUser, restaurantService, orderPersistence);
        order.verify(authenticatedUser).getAuthenticatedUserId();
        order.verify(restaurantService).isEmployeeOfRestaurant(EMPLOYEE_ID, RESTAURANT_ID);
        order.verify(orderPersistence).getOrdersByRestaurantAndStatus(RESTAURANT_ID, STATUS, PAGE, SIZE);
        assertSame(page, result);
    }

    @Test
    void getOrdersShouldThrowNoRestaurantEmployeeExceptionWhenEmployeeWorksElsewhere() {
        givenEmployeeOfRestaurant(false);

        NoRestaurantEmployeeException exception = assertThrows(NoRestaurantEmployeeException.class,
                () -> orderUseCase.getOrdersByRestaurantAndStatus(RESTAURANT_ID, STATUS, PAGE, SIZE));

        assertEquals(NO_RESTAURANT_EMPLOYEE_MESSAGE, exception.getMessage());
        verify(orderPersistence, never()).getOrdersByRestaurantAndStatus(anyLong(), any(), anyInt(), anyInt());
    }

    @ParameterizedTest
    @EnumSource(OrderStatus.class)
    void getOrdersShouldPassStatusAndPaginationUnchangedToPersistence(OrderStatus status) {
        givenEmployeeOfRestaurant(true);
        when(orderPersistence.getOrdersByRestaurantAndStatus(RESTAURANT_ID, status, 3, 20))
                .thenReturn(PageModel.of(List.of(), 3, 20, false));

        orderUseCase.getOrdersByRestaurantAndStatus(RESTAURANT_ID, status, 3, 20);

        // the page stays 1-based here: the adapter converts it
        verify(orderPersistence).getOrdersByRestaurantAndStatus(RESTAURANT_ID, status, 3, 20);
    }

    // ---------- Assign chef ----------

    @Test
    void markOrderAsInPreparationAndMoveOrderToInPreparation() {
        OrderModel pendingOrder = givenOrderOfRestaurant(OrderStatus.PENDING);
        givenEmployeeOfRestaurant(true);
        givenOrdersInPreparationPage();

        orderUseCase.markOrderAsInPreparation(ORDER_ID);

        ArgumentCaptor<OrderModel> captor = ArgumentCaptor.forClass(OrderModel.class);
        verify(orderPersistence).saveOrder(captor.capture());
        OrderModel saved = captor.getValue();
        assertSame(pendingOrder, saved);
        assertEquals(EMPLOYEE_ID, saved.getChefId());
        assertEquals(OrderStatus.IN_PREPARATION, saved.getStatus());
    }

    @Test
    void markOrderAsInPreparationShouldReturnTheFirstPageOfOrdersInPreparationOfTheRestaurant() {
        givenOrderOfRestaurant(OrderStatus.PENDING);
        givenEmployeeOfRestaurant(true);
        PageModel<OrderModel> page = givenOrdersInPreparationPage();

        PageModel<OrderModel> result = orderUseCase.markOrderAsInPreparation(ORDER_ID);

        assertSame(page, result);
        verify(orderPersistence).getOrdersByRestaurantAndStatus(
                RESTAURANT_ID, OrderStatus.IN_PREPARATION, ASSIGNED_PAGE, ASSIGNED_SIZE);
    }

    @Test
    void markOrderAsInPreparationShouldValidateEverythingBeforeSavingAndListAfterSaving() {
        givenOrderOfRestaurant(OrderStatus.PENDING);
        givenEmployeeOfRestaurant(true);
        givenOrdersInPreparationPage();
        when(orderPersistence.saveOrder(any(OrderModel.class))).thenReturn(savedOrder);

        orderUseCase.markOrderAsInPreparation(ORDER_ID);

        InOrder order = inOrder(authenticatedUser, orderPersistence, restaurantService, traceGenerator);
        order.verify(authenticatedUser).getAuthenticatedUserId();
        order.verify(orderPersistence).getOrderById(ORDER_ID);
        order.verify(restaurantService).isEmployeeOfRestaurant(EMPLOYEE_ID, RESTAURANT_ID);
        order.verify(orderPersistence).saveOrder(any(OrderModel.class));
        order.verify(orderPersistence).getOrdersByRestaurantAndStatus(
                RESTAURANT_ID, OrderStatus.IN_PREPARATION, ASSIGNED_PAGE, ASSIGNED_SIZE);
        order.verify(traceGenerator).sendTrace(savedOrder);
    }

    @Test
    void markOrderAsInPreparationShouldPropagateExceptionWhenOrderDoesNotExist() {
        RuntimeException notFound = new RuntimeException("order not found");
        when(authenticatedUser.getAuthenticatedUserId()).thenReturn(EMPLOYEE_ID);
        when(orderPersistence.getOrderById(ORDER_ID)).thenThrow(notFound);

        RuntimeException thrown = assertThrows(RuntimeException.class, () -> orderUseCase.markOrderAsInPreparation(ORDER_ID));

        assertSame(notFound, thrown);
        verifyNoInteractions(restaurantService);
        verify(orderPersistence, never()).saveOrder(any());
        // nothing was saved, so there is nothing to trace
        verifyNoInteractions(traceGenerator);
    }

    @Test
    void markOrderAsInPreparationShouldThrowNoRestaurantEmployeeExceptionWhenEmployeeWorksElsewhere() {
        givenOrderOfRestaurant(OrderStatus.PENDING);
        givenEmployeeOfRestaurant(false);

        NoRestaurantEmployeeException exception = assertThrows(NoRestaurantEmployeeException.class,
                () -> orderUseCase.markOrderAsInPreparation(ORDER_ID));

        assertEquals(NO_RESTAURANT_EMPLOYEE_MESSAGE, exception.getMessage());
        verify(orderPersistence, never()).saveOrder(any());
        // nothing was saved, so there is nothing to trace
        verifyNoInteractions(traceGenerator);
        verify(orderPersistence, never()).getOrdersByRestaurantAndStatus(anyLong(), any(), anyInt(), anyInt());
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = "PENDING", mode = EnumSource.Mode.EXCLUDE)
    void markOrderAsInPreparationShouldThrowInvalidTransitionWhenOrderIsNotPending(OrderStatus status) {
        OrderModel order = givenOrderOfRestaurant(status);
        givenEmployeeOfRestaurant(true);

        InvalidOrderStatusTransitionException exception = assertThrows(InvalidOrderStatusTransitionException.class,
                () -> orderUseCase.markOrderAsInPreparation(ORDER_ID));

        assertEquals(INVALID_STATUS_TRANSITION_MESSAGE.formatted(status.getKey(), OrderStatus.IN_PREPARATION.getKey()),
                exception.getMessage());
        // the order is left untouched
        assertEquals(status, order.getStatus());
        verify(orderPersistence, never()).saveOrder(any());
        // nothing was saved, so there is nothing to trace
        verifyNoInteractions(traceGenerator);
    }

    // ---------- Mark as ready ----------

    @Test
    void markOrderAsReadyShouldSendTheGeneratedPinToTheClientOfTheOrder() {
        OrderModel order = givenOrderOfRestaurant(OrderStatus.IN_PREPARATION);
        givenEmployeeOfRestaurant(true);
        when(notificationGenerator.generatePin()).thenReturn(PIN);

        orderUseCase.markOrderAsReady(ORDER_ID);

        // the SMS goes to the client of the order, never to the employee in the token
        verify(notificationGenerator).sendNotification(order.getClientId(), PIN);
        ArgumentCaptor<OrderModel> captor = ArgumentCaptor.forClass(OrderModel.class);
        verify(orderPersistence).saveOrder(captor.capture());
        OrderModel saved = captor.getValue();
        assertSame(order, saved);
        assertEquals(PIN, saved.getPin());
        assertEquals(OrderStatus.READY, saved.getStatus());
        // only the PIN and the status change
        assertThat(saved).usingRecursiveComparison()
                .isEqualTo(OrderModelTestBuilder.anOrder()
                        .withId(ORDER_ID)
                        .withRestaurantId(RESTAURANT_ID)
                        .withStatus(OrderStatus.READY)
                        .withPin(PIN)
                        .build());
    }

    @Test
    void markOrderAsReadyShouldValidateThenNotifyAndSaveOnlyAfterTheSmsWasSent() {
        OrderModel order = givenOrderOfRestaurant(OrderStatus.IN_PREPARATION);
        givenEmployeeOfRestaurant(true);
        when(notificationGenerator.generatePin()).thenReturn(PIN);
        when(orderPersistence.saveOrder(order)).thenReturn(savedOrder);

        orderUseCase.markOrderAsReady(ORDER_ID);

        InOrder inOrder = inOrder(authenticatedUser, orderPersistence, restaurantService, notificationGenerator,
                traceGenerator);
        inOrder.verify(authenticatedUser).getAuthenticatedUserId();
        inOrder.verify(orderPersistence).getOrderById(ORDER_ID);
        inOrder.verify(restaurantService).isEmployeeOfRestaurant(EMPLOYEE_ID, RESTAURANT_ID);
        inOrder.verify(notificationGenerator).generatePin();
        inOrder.verify(notificationGenerator).sendNotification(order.getClientId(), PIN);
        inOrder.verify(orderPersistence).saveOrder(order);
        inOrder.verify(traceGenerator).sendTrace(savedOrder);
    }

    @Test
    void markOrderAsReadyShouldNotMarkTheOrderAsReadyWhenTheSmsCannotBeSent() {
        OrderModel order = OrderModelTestBuilder.anOrder()
                .withId(ORDER_ID)
                .withRestaurantId(RESTAURANT_ID)
                .withStatus(OrderStatus.IN_PREPARATION)
                .withPin(null)
                .build();
        when(orderPersistence.getOrderById(ORDER_ID)).thenReturn(order);
        givenEmployeeOfRestaurant(true);
        when(notificationGenerator.generatePin()).thenReturn(PIN);
        RuntimeException smsFailed = new RuntimeException("sms not sent");
        doThrow(smsFailed).when(notificationGenerator).sendNotification(anyLong(), anyString());

        RuntimeException thrown = assertThrows(RuntimeException.class, () -> orderUseCase.markOrderAsReady(ORDER_ID));

        assertSame(smsFailed, thrown);
        // the order keeps its previous state and nothing is saved
        assertEquals(OrderStatus.IN_PREPARATION, order.getStatus());
        assertNull(order.getPin());
        verify(orderPersistence, never()).saveOrder(any());
        // nothing was saved, so there is nothing to trace
        verifyNoInteractions(traceGenerator);
    }

    @Test
    void markOrderAsReadyShouldPropagateExceptionWhenOrderDoesNotExist() {
        RuntimeException notFound = new RuntimeException("order not found");
        when(authenticatedUser.getAuthenticatedUserId()).thenReturn(EMPLOYEE_ID);
        when(orderPersistence.getOrderById(ORDER_ID)).thenThrow(notFound);

        RuntimeException thrown = assertThrows(RuntimeException.class, () -> orderUseCase.markOrderAsReady(ORDER_ID));

        assertSame(notFound, thrown);
        verifyNoInteractions(restaurantService, notificationGenerator);
        verify(orderPersistence, never()).saveOrder(any());
        // nothing was saved, so there is nothing to trace
        verifyNoInteractions(traceGenerator);
    }

    @Test
    void markOrderAsReadyShouldThrowNoRestaurantEmployeeExceptionWhenEmployeeWorksElsewhere() {
        givenOrderOfRestaurant(OrderStatus.IN_PREPARATION);
        givenEmployeeOfRestaurant(false);

        NoRestaurantEmployeeException exception = assertThrows(NoRestaurantEmployeeException.class,
                () -> orderUseCase.markOrderAsReady(ORDER_ID));

        assertEquals(NO_RESTAURANT_EMPLOYEE_MESSAGE, exception.getMessage());
        verifyNoInteractions(notificationGenerator);
        verify(orderPersistence, never()).saveOrder(any());
        // nothing was saved, so there is nothing to trace
        verifyNoInteractions(traceGenerator);
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = "IN_PREPARATION", mode = EnumSource.Mode.EXCLUDE)
    void markOrderAsReadyShouldThrowInvalidTransitionWhenOrderIsNotInPreparation(OrderStatus status) {
        OrderModel order = givenOrderOfRestaurant(status);
        givenEmployeeOfRestaurant(true);

        InvalidOrderStatusTransitionException exception = assertThrows(InvalidOrderStatusTransitionException.class,
                () -> orderUseCase.markOrderAsReady(ORDER_ID));

        assertEquals(INVALID_STATUS_TRANSITION_MESSAGE.formatted(status.getKey(), OrderStatus.READY.getKey()),
                exception.getMessage());
        // no PIN is generated nor sent, and the order is left untouched
        assertEquals(status, order.getStatus());
        verifyNoInteractions(notificationGenerator);
        verify(orderPersistence, never()).saveOrder(any());
        // nothing was saved, so there is nothing to trace
        verifyNoInteractions(traceGenerator);
    }

    // ---------- Mark as delivered ----------

    @Test
    void markOrderAsDeliveredShouldSaveTheOrderAsDeliveredKeepingThePin() {
        OrderModel order = givenOrderWithPin(OrderStatus.READY, PIN);
        givenEmployeeOfRestaurant(true);

        orderUseCase.markOrderAsDelivered(ORDER_ID, PIN);

        ArgumentCaptor<OrderModel> captor = ArgumentCaptor.forClass(OrderModel.class);
        verify(orderPersistence).saveOrder(captor.capture());
        OrderModel saved = captor.getValue();
        assertSame(order, saved);
        assertEquals(OrderStatus.DELIVERED, saved.getStatus());
        assertEquals(PIN, saved.getPin());
        // only the status changes
        assertThat(saved).usingRecursiveComparison()
                .isEqualTo(OrderModelTestBuilder.anOrder()
                        .withId(ORDER_ID)
                        .withRestaurantId(RESTAURANT_ID)
                        .withStatus(OrderStatus.DELIVERED)
                        .withPin(PIN)
                        .build());
    }

    @Test
    void markOrderAsDeliveredShouldValidateEverythingBeforeSaving() {
        OrderModel order = givenOrderWithPin(OrderStatus.READY, PIN);
        givenEmployeeOfRestaurant(true);
        when(orderPersistence.saveOrder(order)).thenReturn(savedOrder);

        orderUseCase.markOrderAsDelivered(ORDER_ID, PIN);

        InOrder inOrder = inOrder(authenticatedUser, orderPersistence, restaurantService, traceGenerator);
        inOrder.verify(authenticatedUser).getAuthenticatedUserId();
        inOrder.verify(orderPersistence).getOrderById(ORDER_ID);
        inOrder.verify(restaurantService).isEmployeeOfRestaurant(EMPLOYEE_ID, RESTAURANT_ID);
        inOrder.verify(orderPersistence).saveOrder(order);
        inOrder.verify(traceGenerator).sendTrace(savedOrder);
        // delivering an order never sends a notification
        verifyNoInteractions(notificationGenerator);
    }

    @Test
    void markOrderAsDeliveredShouldThrowInvalidPinExceptionWhenPinDoesNotMatch() {
        String typedPin = "9999";
        OrderModel order = givenOrderWithPin(OrderStatus.READY, PIN);
        givenEmployeeOfRestaurant(true);

        InvalidPinException exception = assertThrows(InvalidPinException.class,
                () -> orderUseCase.markOrderAsDelivered(ORDER_ID, typedPin));

        assertEquals(INVALID_PIN_MESSAGE, exception.getMessage());
        // the order stays ready, so the employee can try again
        assertEquals(OrderStatus.READY, order.getStatus());
        verify(orderPersistence, never()).saveOrder(any());
        // nothing was saved, so there is nothing to trace
        verifyNoInteractions(traceGenerator);
    }

    @Test
    void markOrderAsDeliveredShouldPropagateExceptionWhenOrderDoesNotExist() {
        RuntimeException notFound = new RuntimeException("order not found");
        when(authenticatedUser.getAuthenticatedUserId()).thenReturn(EMPLOYEE_ID);
        when(orderPersistence.getOrderById(ORDER_ID)).thenThrow(notFound);

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> orderUseCase.markOrderAsDelivered(ORDER_ID, PIN));

        assertSame(notFound, thrown);
        verifyNoInteractions(restaurantService);
        verify(orderPersistence, never()).saveOrder(any());
        // nothing was saved, so there is nothing to trace
        verifyNoInteractions(traceGenerator);
    }

    @Test
    void markOrderAsDeliveredShouldThrowNoRestaurantEmployeeExceptionWhenEmployeeWorksElsewhere() {
        givenOrderWithPin(OrderStatus.READY, PIN);
        givenEmployeeOfRestaurant(false);

        NoRestaurantEmployeeException exception = assertThrows(NoRestaurantEmployeeException.class,
                () -> orderUseCase.markOrderAsDelivered(ORDER_ID, PIN));

        assertEquals(NO_RESTAURANT_EMPLOYEE_MESSAGE, exception.getMessage());
        verify(orderPersistence, never()).saveOrder(any());
        // nothing was saved, so there is nothing to trace
        verifyNoInteractions(traceGenerator);
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = "READY", mode = EnumSource.Mode.EXCLUDE)
    void markOrderAsDeliveredShouldThrowInvalidTransitionWhenOrderIsNotReady(OrderStatus status) {
        // the order has no PIN: if the PIN were checked first, this would fail with InvalidPinException
        OrderModel order = givenOrderWithPin(status, null);
        givenEmployeeOfRestaurant(true);

        InvalidOrderStatusTransitionException exception = assertThrows(InvalidOrderStatusTransitionException.class,
                () -> orderUseCase.markOrderAsDelivered(ORDER_ID, PIN));

        assertEquals(INVALID_STATUS_TRANSITION_MESSAGE.formatted(status.getKey(), OrderStatus.DELIVERED.getKey()),
                exception.getMessage());
        assertEquals(status, order.getStatus());
        verify(orderPersistence, never()).saveOrder(any());
        // nothing was saved, so there is nothing to trace
        verifyNoInteractions(traceGenerator);
    }

    // ---------- Cancel order ----------

    @Test
    void markOrderAsCancelledShouldSaveTheOrderAsCancelled() {
        OrderModel order = givenOrderOfClient(OrderStatus.PENDING);
        when(authenticatedUser.getAuthenticatedUserId()).thenReturn(CLIENT_ID);

        orderUseCase.markOrderAsCancelled(ORDER_ID);

        ArgumentCaptor<OrderModel> captor = ArgumentCaptor.forClass(OrderModel.class);
        verify(orderPersistence).saveOrder(captor.capture());
        OrderModel saved = captor.getValue();
        assertSame(order, saved);
        assertEquals(OrderStatus.CANCELLED, saved.getStatus());
        // only the status changes
        assertThat(saved).usingRecursiveComparison()
                .isEqualTo(OrderModelTestBuilder.anOrder()
                        .withId(ORDER_ID)
                        .withClientId(CLIENT_ID)
                        .withStatus(OrderStatus.CANCELLED)
                        .build());
    }

    @Test
    void markOrderAsCancelledShouldValidateEverythingBeforeSaving() {
        OrderModel order = givenOrderOfClient(OrderStatus.PENDING);
        when(authenticatedUser.getAuthenticatedUserId()).thenReturn(CLIENT_ID);
        when(orderPersistence.saveOrder(order)).thenReturn(savedOrder);

        orderUseCase.markOrderAsCancelled(ORDER_ID);

        InOrder inOrder = inOrder(authenticatedUser, orderPersistence, traceGenerator);
        inOrder.verify(authenticatedUser).getAuthenticatedUserId();
        inOrder.verify(orderPersistence).getOrderById(ORDER_ID);
        inOrder.verify(orderPersistence).saveOrder(order);
        inOrder.verify(traceGenerator).sendTrace(savedOrder);
        // the client cancels their own order: no restaurant check and no notification
        verifyNoInteractions(restaurantService, notificationGenerator);
    }

    @Test
    void markOrderAsCancelledShouldPropagateExceptionWhenOrderDoesNotExist() {
        RuntimeException notFound = new RuntimeException("order not found");
        when(authenticatedUser.getAuthenticatedUserId()).thenReturn(CLIENT_ID);
        when(orderPersistence.getOrderById(ORDER_ID)).thenThrow(notFound);

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> orderUseCase.markOrderAsCancelled(ORDER_ID));

        assertSame(notFound, thrown);
        verify(orderPersistence, never()).saveOrder(any());
        // nothing was saved, so there is nothing to trace
        verifyNoInteractions(traceGenerator);
    }

    @Test
    void markOrderAsCancelledShouldThrowNotOrderOwnerExceptionWhenOrderBelongsToAnotherClient() {
        OrderModel order = givenOrderOfClient(OrderStatus.PENDING);
        when(authenticatedUser.getAuthenticatedUserId()).thenReturn(OTHER_CLIENT_ID);

        NotOrderOwnerException exception = assertThrows(NotOrderOwnerException.class,
                () -> orderUseCase.markOrderAsCancelled(ORDER_ID));

        assertEquals(NOT_ORDER_OWNER_MESSAGE, exception.getMessage());
        assertEquals(OrderStatus.PENDING, order.getStatus());
        verify(orderPersistence, never()).saveOrder(any());
        // nothing was saved, so there is nothing to trace
        verifyNoInteractions(traceGenerator);
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = "PENDING", mode = EnumSource.Mode.EXCLUDE)
    void markOrderAsCancelledShouldThrowInvalidTransitionWithFixedMessageWhenOrderIsNotPending(OrderStatus status) {
        OrderModel order = givenOrderOfClient(status);
        when(authenticatedUser.getAuthenticatedUserId()).thenReturn(CLIENT_ID);

        InvalidOrderStatusTransitionException exception = assertThrows(InvalidOrderStatusTransitionException.class,
                () -> orderUseCase.markOrderAsCancelled(ORDER_ID));

        // same message for every status, as the user story requires
        assertEquals(ORDER_NOT_CANCELLABLE_MESSAGE, exception.getMessage());
        assertEquals(status, order.getStatus());
        verify(orderPersistence, never()).saveOrder(any());
        // nothing was saved, so there is nothing to trace
        verifyNoInteractions(traceGenerator);
    }

    // ---------- Helpers ----------

    private void givenRestaurantExists() {
        when(authenticatedUser.getAuthenticatedUserId()).thenReturn(CLIENT_ID);
        when(restaurantService.getRestaurantById(restaurant.getId())).thenReturn(restaurant);
    }

    private void givenValidDishes() {
        givenRestaurantExists();
        when(dishService.getActiveDishIdsByIdsAndRestaurant(List.of(DISH_ID), restaurant.getId()))
                .thenReturn(List.of(DISH_ID));
    }

    private void givenValidOrder() {
        givenValidDishes();
        when(orderPersistence.existsOrderInProgressByRestaurantIdAndClientId(restaurant.getId(), CLIENT_ID)).thenReturn(false);
        when(dateUtil.now()).thenReturn(NOW);
    }

    private void givenEmployeeOfRestaurant(boolean belongs) {
        when(authenticatedUser.getAuthenticatedUserId()).thenReturn(EMPLOYEE_ID);
        when(restaurantService.isEmployeeOfRestaurant(EMPLOYEE_ID, RESTAURANT_ID)).thenReturn(belongs);
    }

    private OrderModel givenOrderOfRestaurant(OrderStatus status) {
        OrderModel order = OrderModelTestBuilder.anOrder()
                .withId(ORDER_ID)
                .withRestaurantId(RESTAURANT_ID)
                .withStatus(status)
                .build();
        when(orderPersistence.getOrderById(ORDER_ID)).thenReturn(order);
        return order;
    }

    private OrderModel givenOrderWithPin(OrderStatus status, String pin) {
        OrderModel order = OrderModelTestBuilder.anOrder()
                .withId(ORDER_ID)
                .withRestaurantId(RESTAURANT_ID)
                .withStatus(status)
                .withPin(pin)
                .build();
        when(orderPersistence.getOrderById(ORDER_ID)).thenReturn(order);
        return order;
    }

    private OrderModel givenOrderOfClient(OrderStatus status) {
        OrderModel order = OrderModelTestBuilder.anOrder()
                .withId(ORDER_ID)
                .withClientId(CLIENT_ID)
                .withStatus(status)
                .build();
        when(orderPersistence.getOrderById(ORDER_ID)).thenReturn(order);
        return order;
    }

    private PageModel<OrderModel> givenOrdersInPreparationPage() {
        PageModel<OrderModel> page = PageModel.of(List.of(savedOrder), ASSIGNED_PAGE, ASSIGNED_SIZE, false);
        when(orderPersistence.getOrdersByRestaurantAndStatus(
                RESTAURANT_ID, OrderStatus.IN_PREPARATION, ASSIGNED_PAGE, ASSIGNED_SIZE)).thenReturn(page);
        return page;
    }
}
