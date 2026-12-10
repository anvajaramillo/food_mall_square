package com.food.mall.square.domain.api;

import com.food.mall.square.domain.model.PageModel;
import com.food.mall.square.domain.model.RestaurantModel;

public interface IRestaurantServicePort {

    RestaurantModel createRestaurant(RestaurantModel restaurant);

    RestaurantModel getRestaurantByNit(String nit);

    PageModel<RestaurantModel> getRestaurants(int page, int size);

    RestaurantModel getRestaurantById(Long id);

    boolean isEmployeeOfRestaurant(Long employeeId, Long restaurantId);
}
