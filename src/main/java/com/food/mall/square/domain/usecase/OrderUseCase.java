package com.food.mall.square.domain.usecase;

import com.food.mall.square.domain.api.IDishServicePort;
import com.food.mall.square.domain.api.IOrderServicePort;
import com.food.mall.square.domain.api.IRestaurantServicePort;
import com.food.mall.square.domain.commonutil.DateUtil;
import com.food.mall.square.domain.exception.DishNotFoundInRestaurantException;
import com.food.mall.square.domain.exception.OrderInProgressException;
import com.food.mall.square.domain.model.OrderDishModel;
import com.food.mall.square.domain.model.OrderModel;
import com.food.mall.square.domain.model.OrderStatus;
import com.food.mall.square.domain.model.RestaurantModel;
import com.food.mall.square.domain.spi.persistence.IOrderPersistencePort;
import com.food.mall.square.domain.spi.security.IAuthenticatedUserPort;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

public class OrderUseCase implements IOrderServicePort {

    private static final String ORDER_IN_PROGRESS_MESSAGE = "Ya tienes un pedido en proceso";
    private static final String DISH_NOT_FOUND_IN_RESTAURANT_MESSAGE = "Uno o más platos no existen o no pertenecen a este restaurante";

    private final IOrderPersistencePort orderPersistence;
    private final IDishServicePort dishService;
    private final IRestaurantServicePort restaurantService;
    private final IAuthenticatedUserPort authenticatedUser;
    private final DateUtil dateUtil;

    public OrderUseCase(IOrderPersistencePort orderPersistence,
                        IDishServicePort dishService,
                        IRestaurantServicePort restaurantService,
                        IAuthenticatedUserPort authenticatedUser,
                        DateUtil dateUtil) {
        this.orderPersistence = orderPersistence;
        this.dishService = dishService;
        this.restaurantService = restaurantService;
        this.authenticatedUser = authenticatedUser;
        this.dateUtil = dateUtil;
    }

    @Override
    public OrderModel createOrder(OrderModel order) {
        // the client always comes from the token, never from the request body
        Long clientId = authenticatedUser.getAuthenticatedUserId();
        // fails with 404 when the restaurant does not exist
        RestaurantModel restaurant = restaurantService.getRestaurantById(order.getRestaurant().getId());
        validateDishes(order.getDishes(), restaurant.getId());
        validateNoOrderInProgress(clientId);

        order.setClientId(clientId);
        order.setRestaurant(restaurant);
        order.setStatus(OrderStatus.PENDING);
        order.setDateTime(dateUtil.now());
        // the chef is assigned later, when an employee takes the order
        order.setChefId(null);
        return orderPersistence.createOrder(order);
    }

    // A client can only have one order that is not in a final status
    private void validateNoOrderInProgress(Long clientId) {
        if (orderPersistence.existsOrderInProgressByClientId(clientId)) {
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
}