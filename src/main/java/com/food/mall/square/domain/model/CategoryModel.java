package com.food.mall.square.domain.model;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class CategoryModel {

    private Long id;
    private String name;
    private String description;

}