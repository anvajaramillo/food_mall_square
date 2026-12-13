package com.food.mall.square.domain.usecase;

import com.food.mall.square.domain.api.IDishServicePort;
import com.food.mall.square.domain.api.IOrderServicePort;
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
import com.food.mall.square.domain.model.OrderDishModel;
import com.food.mall.square.domain.model.OrderModel;
import com.food.mall.square.domain.model.OrderStatus;
import com.food.mall.square.domain.model.PageModel;
import com.food.mall.square.domain.model.RestaurantModel;
import com.food.mall.square.domain.spi.persistence.IOrderPersistencePort;
import com.food.mall.square.domain.spi.security.IAuthenticatedUserPort;

import java.util.List;

public class OrderUseCase implements IOrderServicePort {

    private static final String ORDER_IN_PROGRESS_MESSAGE = "Ya tienes un pedido en proceso";
    private static final String DISH_NOT_FOUND_IN_RESTAURANT_MESSAGE = "Uno o más platos no existen o no pertenecen a este restaurante";
    private static final String NO_RESTAURANT_EMPLOYEE_MESSAGE = "No perteneces a este restaurante";
    private static final String INVALID_STATUS_TRANSITION_MESSAGE = "El pedido está en estado %s y no puede pasar a %s";
    private static final String INVALID_PIN_MESSAGE = "El PIN ingresado no es válido";
    private static final String NOT_ORDER_OWNER_MESSAGE = "No puedes cancelar un pedido que no es tuyo";
    private static final String ORDER_NOT_CANCELLABLE_MESSAGE = "Lo sentimos, tu pedido ya está en preparación y no puede cancelarse";
    // the response of the chef assignment is the first page of the orders in preparation
    private static final int DEFAULT_ORDERS_PAGE = 1;
    private static final int DEFAULT_ORDERS_SIZE = 10;

    private final IOrderPersistencePort orderPersistence;
    private final IDishServicePort dishService;
    private final IRestaurantServicePort restaurantService;
    private final IAuthenticatedUserPort authenticatedUser;
    private final NotificationGenerator notificationGenerator;
    private final TraceGenerator traceGenerator;
    private final DateUtil dateUtil;

    public OrderUseCase(IOrderPersistencePort orderPersistence,
                        IDishServicePort dishService,
                        IRestaurantServicePort restaurantService,
                        IAuthenticatedUserPort authenticatedUser,
                        NotificationGenerator notificationGenerator,
                        TraceGenerator traceGenerator,
                        DateUtil dateUtil) {
        this.orderPersistence = orderPersistence;
        this.dishService = dishService;
        this.restaurantService = restaurantService;
        this.authenticatedUser = authenticatedUser;
        this.notificationGenerator = notificationGenerator;
        this.traceGenerator = traceGenerator;
        this.dateUtil = dateUtil;
    }

    @Override
    public OrderModel createOrder(OrderModel order) {
        // the client always comes from the token, never from the request body
        Long clientId = authenticatedUser.getAuthenticatedUserId();
        // fails with 404 when the restaurant does not exist
        RestaurantModel restaurant = restaurantService.getRestaurantById(order.getRestaurantId());
        validateDishes(order.getDishes(), restaurant.getId());
        validateNoOrderInProgress(restaurant.getId(), clientId);

        order.setClientId(clientId);
        order.setStatus(OrderStatus.PENDING);
        order.setDateTime(dateUtil.now());
        // the chef is assigned later, when an employee takes the order
        order.setChefId(null);
        OrderModel savedOrder = orderPersistence.saveOrder(order);
        traceGenerator.sendTrace(savedOrder);
        return savedOrder;
    }

    // A client can only have one order that is not in a final status in one restaurant
    private void validateNoOrderInProgress(Long restaurantId, Long clientId) {
        if (orderPersistence.existsOrderInProgressByRestaurantIdAndClientId(restaurantId, clientId)) {
            throw new OrderInProgressException(ORDER_IN_PROGRESS_MESSAGE);
        }
    }

    // Every dish must exist, belong to the restaurant and be active
    private void validateDishes(List<OrderDishModel> orderDishes, Long restaurantId) {
        List<Long> dishIds = orderDishes.stream()
                .map(orderDish -> orderDish.getDish().getId())
                .toList();
        List<Long> validDishIds = dishService.getActiveDishIdsByIdsAndRestaurant(dishIds, restaurantId);

        // any requested dish that did not come back is missing, from another restaurant or inactive
        if (validDishIds.size() != dishIds.size()) {
            throw new DishNotFoundInRestaurantException(DISH_NOT_FOUND_IN_RESTAURANT_MESSAGE);
        }
    }

    @Override
    public PageModel<OrderModel> getOrdersByRestaurantAndStatus(Long restaurantId, OrderStatus status, int page, int size) {
        // the employee always comes from the token
        validateEmployeeOfRestaurant(authenticatedUser.getAuthenticatedUserId(), restaurantId);
        return orderPersistence.getOrdersByRestaurantAndStatus(restaurantId, status, page, size);
    }

    // An employee can only see the orders of the restaurant they work for
    private void validateEmployeeOfRestaurant(Long employeeId, Long restaurantId) {
        if (!restaurantService.isEmployeeOfRestaurant(employeeId, restaurantId)) {
            throw new NoRestaurantEmployeeException(NO_RESTAURANT_EMPLOYEE_MESSAGE);
        }
    }

    @Override
    public PageModel<OrderModel> markOrderAsInPreparation(Long orderId) {
        // the chef is the employee in the token
        Long employeeId = authenticatedUser.getAuthenticatedUserId();
        // fails with 404 when the order does not exist
        OrderModel order = orderPersistence.getOrderById(orderId);
        validateEmployeeOfRestaurant(employeeId, order.getRestaurantId());
        validateTransition(order.getStatus(), OrderStatus.IN_PREPARATION);

        order.setChefId(employeeId);
        order.setStatus(OrderStatus.IN_PREPARATION);
        OrderModel savedOrder = orderPersistence.saveOrder(order);
        PageModel<OrderModel> pageOrderModel = orderPersistence.getOrdersByRestaurantAndStatus(order.getRestaurantId(),
                OrderStatus.IN_PREPARATION, DEFAULT_ORDERS_PAGE, DEFAULT_ORDERS_SIZE);
        traceGenerator.sendTrace(savedOrder);
        return pageOrderModel;
    }

    @Override
    public void markOrderAsReady(Long orderId) {
        Long employeeId = authenticatedUser.getAuthenticatedUserId();
        // fails with 404 when the order does not exist
        OrderModel order = orderPersistence.getOrderById(orderId);
        validateEmployeeOfRestaurant(employeeId, order.getRestaurantId());
        validateTransition(order.getStatus(), OrderStatus.READY);

        String pin = notificationGenerator.generatePin();
        notificationGenerator.sendNotification(order.getClientId(), pin);
        // if the SMS fails the exception stops the flow and the order is not marked as ready
        order.setPin(pin);
        order.setStatus(OrderStatus.READY);
        OrderModel savedOrder = orderPersistence.saveOrder(order);
        traceGenerator.sendTrace(savedOrder);
    }

    @Override
    public void markOrderAsDelivered(Long orderId, String pin) {
        Long employeeId = authenticatedUser.getAuthenticatedUserId();
        // fails with 404 when the order does not exist
        OrderModel order = orderPersistence.getOrderById(orderId);
        validateEmployeeOfRestaurant(employeeId, order.getRestaurantId());
        // the status goes first: an order that is not ready answers 409, not a PIN error
        validateTransition(order.getStatus(), OrderStatus.DELIVERED);
        validatePin(pin, order.getPin());
        order.setStatus(OrderStatus.DELIVERED);
        OrderModel savedOrder = orderPersistence.saveOrder(order);
        traceGenerator.sendTrace(savedOrder);
    }

    // The employee types the PIN the client received by SMS; attempts are unlimited
    private void validatePin(String typedPin, String orderPin) {
        if (!typedPin.equals(orderPin)) {
            throw new InvalidPinException(INVALID_PIN_MESSAGE);
        }
    }

    @Override
    public void markOrderAsCancelled(Long orderId) {
        // the client always comes from the token
        Long clientId = authenticatedUser.getAuthenticatedUserId();
        // fails with 404 when the order does not exist
        OrderModel order = orderPersistence.getOrderById(orderId);
        validateOrderOwner(clientId, order.getClientId());
        validateCancellable(order.getStatus());

        order.setStatus(OrderStatus.CANCELLED);
        OrderModel savedOrder = orderPersistence.saveOrder(order);
        traceGenerator.sendTrace(savedOrder);
    }

    // A client can only cancel their own orders
    private void validateOrderOwner(Long clientId, Long orderClientId) {
        if (!clientId.equals(orderClientId)) {
            throw new NotOrderOwnerException(NOT_ORDER_OWNER_MESSAGE);
        }
    }

    // Only pending orders can be cancelled; the message is the same for every other status
    private void validateCancellable(OrderStatus current) {
        if (!current.canTransitionTo(OrderStatus.CANCELLED)) {
            throw new InvalidOrderStatusTransitionException(ORDER_NOT_CANCELLABLE_MESSAGE);
        }
    }

    private void validateTransition(OrderStatus current, OrderStatus target) {
        if (!current.canTransitionTo(target)) {
            throw new InvalidOrderStatusTransitionException(
                    INVALID_STATUS_TRANSITION_MESSAGE.formatted(current.getKey(), target.getKey()));
        }
    }
}