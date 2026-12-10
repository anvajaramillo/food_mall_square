package com.food.mall.square.domain.spi.persistence;

import com.food.mall.square.domain.model.PageModel;
import com.food.mall.square.domain.model.RestaurantModel;

public interface IRestaurantPersistencePort {

    RestaurantModel createRestaurant(RestaurantModel restaurantModel);

    RestaurantModel getRestaurantByNit(String nit);

    PageModel<RestaurantModel> getRestaurants(int page, int size);

    RestaurantModel getRestaurantById(Long id);
}
