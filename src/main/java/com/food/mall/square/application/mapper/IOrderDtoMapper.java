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

import java.util.List;

@Mapper(componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE,
        unmappedSourcePolicy = ReportingPolicy.IGNORE)
public interface IOrderDtoMapper extends IPageDtoMapper {

    OrderModel toModel(OrderRequestDto order);

    @Mapping(target = "dish.id", source = "dishId")
    OrderDishModel toModel(OrderDishRequestDto orderDish);

    @Mapping(target = "status", source = "status.key")
    OrderResponseDto toResponse(OrderModel order);

    @Mapping(target = "dishId", source = "dish.id")
    @Mapping(target = "dishName", source = "dish.name")
    OrderDishResponseDto toResponse(OrderDishModel orderDish);

    List<OrderResponseDto> toResponseList(List<OrderModel> orders);
}