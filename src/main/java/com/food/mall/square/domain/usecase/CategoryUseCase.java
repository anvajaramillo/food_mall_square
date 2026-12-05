package com.food.mall.square.domain.usecase;

import com.food.mall.square.domain.api.ICategoryServicePort;
import com.food.mall.square.domain.model.CategoryModel;
import com.food.mall.square.domain.spi.persistence.ICategoryPersistencePort;

public class CategoryUseCase implements ICategoryServicePort {

    private final ICategoryPersistencePort categoryPersistence;

    public CategoryUseCase(ICategoryPersistencePort categoryPersistence) {
        this.categoryPersistence = categoryPersistence;
    }

    @Override
    public CategoryModel getCategoryByName(String name) {
        return categoryPersistence.getCategoryByName(name);
    }
}
