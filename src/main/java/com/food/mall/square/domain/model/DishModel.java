package com.food.mall.square.domain.model;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class DishModel {

    private Long id;
    private String name;
    private String description;
    private Integer price;
    private String urlImage;
    private Boolean active;
    private CategoryModel category;
    private RestaurantModel restaurant;

}