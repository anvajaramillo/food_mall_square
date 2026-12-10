package com.food.mall.square.application.handler.impl;

import com.food.mall.square.application.dto.request.RestaurantRequestDto;
import com.food.mall.square.application.dto.response.PageResponseDto;
import com.food.mall.square.application.dto.response.RestaurantResponseDto;
import com.food.mall.square.application.handler.IRestaurantHandler;
import com.food.mall.square.application.mapper.IRestaurantDtoMapper;
import com.food.mall.square.domain.api.IRestaurantServicePort;
import com.food.mall.square.domain.model.RestaurantModel;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class RestaurantHandler implements IRestaurantHandler {

    private final IRestaurantServicePort restaurantService;
    private final IRestaurantDtoMapper restaurantDtoMapper;

    @Override
    public RestaurantResponseDto createRestaurant(RestaurantRequestDto restaurant) {
        RestaurantModel restaurantModel = restaurantService.createRestaurant(restaurantDtoMapper.toModel(restaurant));
        return restaurantDtoMapper.toResponse(restaurantModel);
    }

    @Override
    public PageResponseDto<RestaurantResponseDto> getRestaurants(int page, int size) {
        return restaurantDtoMapper.toPageResponse(restaurantService.getRestaurants(page, size),
                restaurantDtoMapper::toSummaryResponseList);
    }
}