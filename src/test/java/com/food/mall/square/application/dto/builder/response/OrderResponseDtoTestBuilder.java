package com.food.mall.square.application.dto.builder.response;

import com.food.mall.square.application.dto.response.OrderDishResponseDto;
import com.food.mall.square.application.dto.response.OrderResponseDto;
import com.food.mall.square.domain.model.OrderStatus;

import java.time.LocalDateTime;
import java.util.List;

public class OrderResponseDtoTestBuilder {

    private Long id = 1L;
    private Long restaurantId = 1L;
    private String status = OrderStatus.PENDING.getKey();
    private LocalDateTime dateTime = LocalDateTime.of(2026, 12, 9, 13, 0, 15);
    private List<OrderDishResponseDto> dishes = List.of(new OrderDishResponseDto(1L, 2));

    private OrderResponseDtoTestBuilder() {
    }

    public static OrderResponseDtoTestBuilder anOrderResponse() {
        return new OrderResponseDtoTestBuilder();
    }

    public OrderResponseDtoTestBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    public OrderResponseDtoTestBuilder withRestaurantId(Long restaurantId) {
        this.restaurantId = restaurantId;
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
        return new OrderResponseDto(id, restaurantId, status, dateTime, dishes);
    }
}