package com.food.mall.square.domain.api;

import com.food.mall.square.domain.model.RestaurantModel;

public interface IRestaurantServicePort {

    RestaurantModel createRestaurant(RestaurantModel restaurant);
    RestaurantModel getRestaurantByNit(String nit);
}
