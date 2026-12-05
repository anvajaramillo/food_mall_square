package com.food.mall.square.domain.spi.persistence;

import com.food.mall.square.domain.model.DishModel;

public interface IDishPersistencePort {

    DishModel createDish(DishModel dishModel);

    DishModel getDishById(Long id);

    DishModel updateDish(DishModel dishModel);
}
