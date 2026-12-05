package com.food.mall.square.application.handler;

import com.food.mall.square.application.dto.request.DishRequestDto;
import com.food.mall.square.application.dto.response.DishResponseDto;

public interface IDishHandler {

    DishResponseDto createDish(DishRequestDto dish);
}