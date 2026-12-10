package com.food.mall.square.application.handler.impl;

import com.food.mall.square.application.dto.request.DishRequestDto;
import com.food.mall.square.application.dto.request.DishStatusRequestDto;
import com.food.mall.square.application.dto.request.DishUpdateRequestDto;
import com.food.mall.square.application.dto.response.DishResponseDto;
import com.food.mall.square.application.dto.response.PageResponseDto;
import com.food.mall.square.application.handler.IDishHandler;
import com.food.mall.square.application.mapper.IDishDtoMapper;
import com.food.mall.square.domain.api.IDishServicePort;
import com.food.mall.square.domain.model.DishModel;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class DishHandler implements IDishHandler {

    private final IDishServicePort dishService;
    private final IDishDtoMapper dishDtoMapper;

    @Override
    public DishResponseDto createDish(DishRequestDto dish) {
        DishModel dishModel = dishService.createDish(dishDtoMapper.toModel(dish));
        return dishDtoMapper.toResponse(dishModel);
    }

    @Override
    public DishResponseDto updateDish(Long id, DishUpdateRequestDto dish) {
        DishModel updatedDish = dishService.updateDish(id, dishDtoMapper.toModel(dish));
        return dishDtoMapper.toResponse(updatedDish);
    }

    @Override
    public DishResponseDto changeDishStatus(Long id, DishStatusRequestDto dishStatus) {
        DishModel updatedDish = dishService.changeDishStatus(id, dishStatus.active());
        return dishDtoMapper.toResponse(updatedDish);
    }

    @Override
    public PageResponseDto<DishResponseDto> getDishesByRestaurant(Long restaurantId, String categoryName,
                                                                  int page, int size) {
        return dishDtoMapper.toPageResponse(dishService.getDishesByRestaurant(restaurantId, categoryName, page, size),
                dishDtoMapper::toMenuResponseList);
    }
}