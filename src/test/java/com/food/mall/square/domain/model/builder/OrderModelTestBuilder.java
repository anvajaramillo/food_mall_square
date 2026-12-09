package com.food.mall.square.domain.model.builder;

import com.food.mall.square.domain.model.OrderDishModel;
import com.food.mall.square.domain.model.OrderModel;
import com.food.mall.square.domain.model.OrderStatus;
import com.food.mall.square.domain.model.RestaurantModel;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class OrderModelTestBuilder {

    public static final LocalDateTime DATE_TIME = LocalDateTime.of(2026, 12, 9, 13, 0, 15);

    private Long id = 1L;
    private Long clientId = 3L;
    private LocalDateTime dateTime = DATE_TIME;
    private OrderStatus status = OrderStatus.PENDING;
    private Long chefId = null;
    private RestaurantModel restaurant = RestaurantModelTestBuilder.aRestaurant().build();
    private List<OrderDishModel> dishes = List.of(OrderDishModelTestBuilder.anOrderDish().build());

    private OrderModelTestBuilder() {
    }

    public static OrderModelTestBuilder anOrder() {
        return new OrderModelTestBuilder();
    }

    public static OrderModelTestBuilder aRequestedOrder() {
        return anOrder()
                .withId(null)
                .withClientId(null)
                .withDateTime(null)
                .withStatus(null)
                .withRestaurant(RestaurantModel.builder()
                        .id(RestaurantModelTestBuilder.aRestaurant().build().getId())
                        .build())
                .withDishes(List.of(OrderDishModelTestBuilder.aRequestedOrderDish().build()));
    }

    public OrderModelTestBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    public OrderModelTestBuilder withClientId(Long clientId) {
        this.clientId = clientId;
        return this;
    }

    public OrderModelTestBuilder withDateTime(LocalDateTime dateTime) {
        this.dateTime = dateTime;
        return this;
    }

    public OrderModelTestBuilder withStatus(OrderStatus status) {
        this.status = status;
        return this;
    }

    public OrderModelTestBuilder withChefId(Long chefId) {
        this.chefId = chefId;
        return this;
    }

    public OrderModelTestBuilder withRestaurant(RestaurantModel restaurant) {
        this.restaurant = restaurant;
        return this;
    }

    public OrderModelTestBuilder withDishes(List<OrderDishModel> dishes) {
        this.dishes = dishes;
        return this;
    }

    public OrderModel build() {
        return OrderModel.builder()
                .id(id)
                .clientId(clientId)
                .dateTime(dateTime)
                .status(status)
                .chefId(chefId)
                .restaurant(restaurant)
                // mutable copy: the use case modifies the order lines
                .dishes(dishes == null ? null : new ArrayList<>(dishes))
                .build();
    }
}