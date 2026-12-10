package com.food.mall.square.domain.spi.persistence;

import com.food.mall.square.domain.model.DishModel;
import com.food.mall.square.domain.model.PageModel;

import java.util.List;

public interface IDishPersistencePort {

    DishModel createDish(DishModel dishModel);

    DishModel getDishById(Long id);

    DishModel updateDish(DishModel dishModel);

    PageModel<DishModel> getActiveDishesByRestaurant(Long restaurantId, int page, int size);

    PageModel<DishModel> getActiveDishesByRestaurantAndCategory(Long restaurantId, Long categoryId, int page, int size);

    List<Long> getActiveDishIdsByIdsAndRestaurant(List<Long> ids, Long restaurantId);
}
