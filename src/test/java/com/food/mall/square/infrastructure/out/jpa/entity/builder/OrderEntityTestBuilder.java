package com.food.mall.square.infrastructure.out.jpa.entity.builder;

import com.food.mall.square.domain.model.OrderStatus;
import com.food.mall.square.domain.model.builder.OrderModelTestBuilder;
import com.food.mall.square.infrastructure.out.jpa.entity.OrderDishEntity;
import com.food.mall.square.infrastructure.out.jpa.entity.OrderEntity;
import com.food.mall.square.infrastructure.out.jpa.entity.RestaurantEntity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class OrderEntityTestBuilder {

    public static final String PIN = "0427";

    private Long id = 1L;
    private Long clientId = 3L;
    private LocalDateTime dateTime = LocalDateTime.of(2026, 12, 9, 13, 0, 15);
    private OrderStatus status = OrderStatus.PENDING;
    private Long chefId = null;
    private RestaurantEntity restaurant = RestaurantEntityTestBuilder.aRestaurant().build();
    private List<OrderDishEntity> dishes = List.of(OrderDishEntityTestBuilder.anOrderDish().build());
    private String pin = PIN;

    private OrderEntityTestBuilder() {
    }

    public static OrderEntityTestBuilder anOrder() {
        return new OrderEntityTestBuilder();
    }

    // Order not yet persisted (no ids in the order nor in its lines), useful for save() tests
    public static OrderEntityTestBuilder aNewOrder() {
        return anOrder()
                .withId(null)
                .withDishes(List.of(OrderDishEntityTestBuilder.aNewOrderDish().build()));
    }

    public OrderEntityTestBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    public OrderEntityTestBuilder withClientId(Long clientId) {
        this.clientId = clientId;
        return this;
    }

    public OrderEntityTestBuilder withDateTime(LocalDateTime dateTime) {
        this.dateTime = dateTime;
        return this;
    }

    public OrderEntityTestBuilder withStatus(OrderStatus status) {
        this.status = status;
        return this;
    }

    public OrderEntityTestBuilder withChefId(Long chefId) {
        this.chefId = chefId;
        return this;
    }

    public OrderEntityTestBuilder withRestaurant(RestaurantEntity restaurant) {
        this.restaurant = restaurant;
        return this;
    }

    public OrderEntityTestBuilder withDishes(List<OrderDishEntity> dishes) {
        this.dishes = dishes;
        return this;
    }

    public OrderEntityTestBuilder withPin(String pin) {
        this.pin = pin;
        return this;
    }

    public OrderEntity build() {
        return OrderEntity.builder()
                .id(id)
                .clientId(clientId)
                .dateTime(dateTime)
                .status(status)
                .chefId(chefId)
                .restaurant(restaurant)
                // mutable copy, as JPA expects for a @OneToMany collection
                .dishes(new ArrayList<>(dishes))
                .pin(pin)
                .build();
    }
}