package com.food.mall.square.domain.api;

import com.food.mall.square.domain.model.DishModel;

public interface IDishServicePort {

    DishModel createDish(DishModel dishModel);

    DishModel updateDish(Long id, DishModel dishChanges);

    DishModel changeDishStatus(Long id, Boolean active);
}
