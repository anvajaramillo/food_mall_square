package com.food.mall.square.application.handler;

import com.food.mall.square.application.dto.request.RestaurantRequestDto;
import com.food.mall.square.application.dto.response.RestaurantResponseDto;

import java.util.List;

public interface IRestaurantHandler {

    RestaurantResponseDto createRestaurant(RestaurantRequestDto restaurant);

    List<RestaurantResponseDto> getRestaurants(int page, int size);
}
