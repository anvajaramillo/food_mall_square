package com.food.mall.square.application.handler;

import com.food.mall.square.application.dto.request.DishRequestDto;
import com.food.mall.square.application.dto.request.DishStatusRequestDto;
import com.food.mall.square.application.dto.request.DishUpdateRequestDto;
import com.food.mall.square.application.dto.response.DishResponseDto;

public interface IDishHandler {

    DishResponseDto createDish(DishRequestDto dish);

    DishResponseDto updateDish(Long id, DishUpdateRequestDto dish);

    DishResponseDto changeDishStatus(Long id, DishStatusRequestDto dishStatus);
}