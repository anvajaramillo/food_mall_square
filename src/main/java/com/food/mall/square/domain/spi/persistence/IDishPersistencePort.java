package com.food.mall.square.domain.spi.persistence;

import com.food.mall.square.domain.model.DishModel;

import java.util.List;

public interface IDishPersistencePort {

    DishModel createDish(DishModel dishModel);

    DishModel getDishById(Long id);

    DishModel updateDish(DishModel dishModel);

    List<DishModel> getActiveDishesByRestaurant(Long restaurantId, int page, int size);

    List<DishModel> getActiveDishesByRestaurantAndCategory(Long restaurantId, Long categoryId, int page, int size);

    List<Long> getActiveDishIdsByIdsAndRestaurant(List<Long> ids, Long restaurantId);
}
