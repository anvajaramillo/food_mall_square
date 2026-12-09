package com.food.mall.square.application.mapper;

import com.food.mall.square.application.dto.request.OrderDishRequestDto;
import com.food.mall.square.application.dto.request.OrderRequestDto;
import com.food.mall.square.application.dto.response.OrderDishResponseDto;
import com.food.mall.square.application.dto.response.OrderResponseDto;
import com.food.mall.square.domain.model.OrderDishModel;
import com.food.mall.square.domain.model.OrderModel;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE,
        unmappedSourcePolicy = ReportingPolicy.IGNORE)
public interface IOrderDtoMapper {

    // only ids: the use case validates the restaurant and the dishes
    @Mapping(target = "restaurant.id", source = "restaurantId")
    OrderModel toModel(OrderRequestDto order);

    @Mapping(target = "dish.id", source = "dishId")
    OrderDishModel toModel(OrderDishRequestDto orderDish);

    // the status is returned with its Spanish key (PENDIENTE), as stored in the database
    @Mapping(target = "restaurantId", source = "restaurant.id")
    @Mapping(target = "status", source = "status.key")
    OrderResponseDto toResponse(OrderModel order);

    @Mapping(target = "dishId", source = "dish.id")
    OrderDishResponseDto toResponse(OrderDishModel orderDish);
}