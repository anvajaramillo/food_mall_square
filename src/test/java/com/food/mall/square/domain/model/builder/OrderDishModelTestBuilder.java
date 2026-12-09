package com.food.mall.square.domain.model.builder;

import com.food.mall.square.domain.model.DishModel;
import com.food.mall.square.domain.model.OrderDishModel;

public class OrderDishModelTestBuilder {

    private Long id = 1L;
    private DishModel dish = DishModelTestBuilder.aDish().build();
    private Integer quantity = 2;

    private OrderDishModelTestBuilder() {
    }

    // Persisted order line with the full dish
    public static OrderDishModelTestBuilder anOrderDish() {
        return new OrderDishModelTestBuilder();
    }

    // Order line as it reaches the use case: no id and a dish with only its id
    public static OrderDishModelTestBuilder aRequestedOrderDish() {
        return anOrderDish()
                .withId(null)
                .withDish(DishModel.builder()
                        .id(DishModelTestBuilder.aDish().build().getId())
                        .build());
    }

    public OrderDishModelTestBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    public OrderDishModelTestBuilder withDish(DishModel dish) {
        this.dish = dish;
        return this;
    }

    public OrderDishModelTestBuilder withQuantity(Integer quantity) {
        this.quantity = quantity;
        return this;
    }

    public OrderDishModel build() {
        return OrderDishModel.builder()
                .id(id)
                .dish(dish)
                .quantity(quantity)
                .build();
    }
}