package com.food.mall.square.application.dto.builder.response;

import com.food.mall.square.application.dto.response.OrderDishResponseDto;
import com.food.mall.square.application.dto.response.OrderResponseDto;
import com.food.mall.square.domain.model.OrderStatus;

import java.time.LocalDateTime;
import java.util.List;

public class OrderResponseDtoTestBuilder {

    public static final Long DISH_ID = 1L;
    public static final String DISH_NAME = "Bandeja paisa";
    public static final Integer QUANTITY = 2;

    private Long id = 1L;
    private Long restaurantId = 1L;
    private Long clientId = 3L;
    // null until an employee takes the order
    private Long chefId = null;
    private String status = OrderStatus.PENDING.getKey();
    private LocalDateTime dateTime = LocalDateTime.of(2026, 12, 9, 13, 0, 15);
    private List<OrderDishResponseDto> dishes = List.of(new OrderDishResponseDto(DISH_ID, DISH_NAME, QUANTITY));

    private OrderResponseDtoTestBuilder() {
    }

    public static OrderResponseDtoTestBuilder anOrderResponse() {
        return new OrderResponseDtoTestBuilder();
    }

    // Response of a just created order: the dishes only carry their id
    public static OrderResponseDtoTestBuilder aCreatedOrderResponse() {
        return anOrderResponse()
                .withDishes(List.of(new OrderDishResponseDto(DISH_ID, null, QUANTITY)));
    }

    public OrderResponseDtoTestBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    public OrderResponseDtoTestBuilder withRestaurantId(Long restaurantId) {
        this.restaurantId = restaurantId;
        return this;
    }

    public OrderResponseDtoTestBuilder withClientId(Long clientId) {
        this.clientId = clientId;
        return this;
    }

    public OrderResponseDtoTestBuilder withChefId(Long chefId) {
        this.chefId = chefId;
        return this;
    }

    public OrderResponseDtoTestBuilder withStatus(String status) {
        this.status = status;
        return this;
    }

    public OrderResponseDtoTestBuilder withDateTime(LocalDateTime dateTime) {
        this.dateTime = dateTime;
        return this;
    }

    public OrderResponseDtoTestBuilder withDishes(List<OrderDishResponseDto> dishes) {
        this.dishes = dishes;
        return this;
    }

    public OrderResponseDto build() {
        return new OrderResponseDto(id, restaurantId, clientId, chefId, status, dateTime, dishes);
    }
}
