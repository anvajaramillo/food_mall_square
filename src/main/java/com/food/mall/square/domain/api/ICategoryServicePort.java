package com.food.mall.square.domain.api;

import com.food.mall.square.domain.model.CategoryModel;

public interface ICategoryServicePort {

    CategoryModel getCategoryByName(String name);
}
