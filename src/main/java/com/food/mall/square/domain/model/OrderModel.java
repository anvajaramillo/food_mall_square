package com.food.mall.square.domain.model;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@Builder
public class OrderModel {

    private Long id;
    private Long clientId;
    private LocalDateTime dateTime;
    private OrderStatus status;
    private Long chefId;
    private String pin;
    private Long restaurantId;
    private List<OrderDishModel> dishes;
}