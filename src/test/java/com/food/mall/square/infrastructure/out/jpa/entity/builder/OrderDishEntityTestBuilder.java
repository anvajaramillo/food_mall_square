package com.food.mall.square.infrastructure.out.jpa.entity.builder;

import com.food.mall.square.infrastructure.out.jpa.entity.DishEntity;
import com.food.mall.square.infrastructure.out.jpa.entity.OrderDishEntity;

public class OrderDishEntityTestBuilder {

    private Long id = 1L;
    private DishEntity dish = DishEntityTestBuilder.aDish().build();
    private Integer quantity = 2;

    private OrderDishEntityTestBuilder() {
    }

    public static OrderDishEntityTestBuilder anOrderDish() {
        return new OrderDishEntityTestBuilder();
    }

    // Order line not yet persisted (no id), useful for save() tests
    public static OrderDishEntityTestBuilder aNewOrderDish() {
        return anOrderDish()
                .withId(null);
    }

    public OrderDishEntityTestBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    public OrderDishEntityTestBuilder withDish(DishEntity dish) {
        this.dish = dish;
        return this;
    }

    public OrderDishEntityTestBuilder withQuantity(Integer quantity) {
        this.quantity = quantity;
        return this;
    }

    public OrderDishEntity build() {
        return OrderDishEntity.builder()
                .id(id)
                .dish(dish)
                .quantity(quantity)
                .build();
    }
}