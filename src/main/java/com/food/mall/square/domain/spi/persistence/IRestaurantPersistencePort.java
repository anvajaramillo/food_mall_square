package com.food.mall.square.domain.spi.persistence;

import com.food.mall.square.domain.model.RestaurantModel;

public interface IRestaurantPersistencePort {

    RestaurantModel createRestaurant(RestaurantModel restaurantModel);

    RestaurantModel getRestaurantByNit(String nit);
}
