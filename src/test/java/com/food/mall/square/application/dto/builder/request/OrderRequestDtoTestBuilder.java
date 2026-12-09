package com.food.mall.square.application.dto.builder.request;

import com.food.mall.square.application.dto.request.OrderDishRequestDto;
import com.food.mall.square.application.dto.request.OrderRequestDto;

import java.util.List;
import java.util.stream.Collectors;

public class OrderRequestDtoTestBuilder {

    public static final Long DISH_ID = 1L;
    public static final Integer QUANTITY = 2;

    private Long restaurantId = 1L;
    private List<OrderDishRequestDto> dishes = List.of(new OrderDishRequestDto(DISH_ID, QUANTITY));

    private OrderRequestDtoTestBuilder() {
    }

    // Valid order: one restaurant and one dish
    public static OrderRequestDtoTestBuilder anOrderRequest() {
        return new OrderRequestDtoTestBuilder();
    }

    public OrderRequestDtoTestBuilder withRestaurantId(Long restaurantId) {
        this.restaurantId = restaurantId;
        return this;
    }

    public OrderRequestDtoTestBuilder withDishes(List<OrderDishRequestDto> dishes) {
        this.dishes = dishes;
        return this;
    }

    public OrderRequestDto build() {
        return new OrderRequestDto(restaurantId, dishes);
    }

    public String toJson() {
        return """
                {
                  "restaurantId": %s,
                  "dishes": %s
                }
                """.formatted(valueOf(restaurantId), dishesToJson());
    }

    private String dishesToJson() {
        if (dishes == null) {
            return "null";
        }
        return dishes.stream()
                .map(OrderRequestDtoTestBuilder::dishToJson)
                .collect(Collectors.joining(", ", "[", "]"));
    }

    private static String dishToJson(OrderDishRequestDto dish) {
        if (dish == null) {
            return "null";
        }
        return "{\"dishId\": %s, \"quantity\": %s}".formatted(valueOf(dish.dishId()), valueOf(dish.quantity()));
    }

    private static String valueOf(Object value) {
        return value == null ? "null" : value.toString();
    }
}