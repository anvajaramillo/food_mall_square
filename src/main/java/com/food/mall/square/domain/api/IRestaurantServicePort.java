package com.food.mall.square.domain.api;

import com.food.mall.square.domain.model.RestaurantModel;

import java.util.List;

public interface IRestaurantServicePort {

    RestaurantModel createRestaurant(RestaurantModel restaurant);

    RestaurantModel getRestaurantByNit(String nit);

    List<RestaurantModel> getRestaurants(int page, int size);

    RestaurantModel getRestaurantById(Long id);
}
