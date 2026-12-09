package com.food.mall.square.infrastructure.out.jpa.mapper;

import com.food.mall.square.domain.model.OrderDishModel;
import com.food.mall.square.domain.model.OrderModel;
import com.food.mall.square.infrastructure.out.jpa.entity.OrderDishEntity;
import com.food.mall.square.infrastructure.out.jpa.entity.OrderEntity;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = "spring",
        uses = {IRestaurantMapper.class, IDishMapper.class},
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface IOrderMapper {

    OrderEntity toEntity(OrderModel order);

    OrderModel toModel(OrderEntity order);

    OrderDishEntity toDishEntity(OrderDishModel orderDish);

    OrderDishModel toDishModel(OrderDishEntity orderDish);
}