package com.food.mall.square.application.mapper;

import com.food.mall.square.application.dto.request.RestaurantRequestDto;
import com.food.mall.square.application.dto.response.RestaurantResponseDto;
import com.food.mall.square.domain.model.RestaurantModel;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE,
        unmappedSourcePolicy = ReportingPolicy.IGNORE)
public interface IRestaurantDtoMapper {

    RestaurantModel toModel(RestaurantRequestDto restaurant);

    RestaurantResponseDto toResponse(RestaurantModel restaurant);
}
