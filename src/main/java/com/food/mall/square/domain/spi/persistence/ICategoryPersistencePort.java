package com.food.mall.square.domain.spi.persistence;

import com.food.mall.square.domain.model.CategoryModel;

public interface ICategoryPersistencePort {

    CategoryModel getCategoryByName(String name);
}
