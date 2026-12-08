package com.food.mall.square.domain.spi.persistence;

import com.food.mall.square.domain.model.RestaurantModel;

import java.util.List;

public interface IRestaurantPersistencePort {

    RestaurantModel createRestaurant(RestaurantModel restaurantModel);

    RestaurantModel getRestaurantByNit(String nit);

    List<RestaurantModel> getRestaurants(int page, int size);

    RestaurantModel getRestaurantById(Long id);
}
