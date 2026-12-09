package com.food.mall.square.domain.model;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class OrderDishModel {

    private Long id;
    private DishModel dish;
    private Integer quantity;
}