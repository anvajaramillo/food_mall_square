package com.food.mall.square.domain.api;

import com.food.mall.square.domain.model.DishModel;
import com.food.mall.square.domain.model.PageModel;

import java.util.List;

public interface IDishServicePort {

    DishModel createDish(DishModel dishModel);

    DishModel updateDish(Long id, DishModel dishChanges);

    DishModel changeDishStatus(Long id, Boolean active);

    PageModel<DishModel> getDishesByRestaurant(Long restaurantId, String categoryName, int page, int size);

    List<Long> getActiveDishIdsByIdsAndRestaurant(List<Long> ids, Long restaurantId);
}
