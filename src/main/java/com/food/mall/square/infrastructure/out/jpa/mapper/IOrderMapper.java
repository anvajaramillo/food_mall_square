package com.food.mall.square.infrastructure.out.jpa.mapper;

import com.food.mall.square.domain.model.OrderDishModel;
import com.food.mall.square.domain.model.OrderModel;
import com.food.mall.square.infrastructure.out.jpa.entity.OrderDishEntity;
import com.food.mall.square.infrastructure.out.jpa.entity.OrderEntity;
import com.food.mall.square.infrastructure.out.jpa.entity.RestaurantEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(
        componentModel = "spring",
        uses = {IRestaurantMapper.class, IDishMapper.class},
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface IOrderMapper {

    @Mapping(target = "restaurant", source = "restaurantId", qualifiedByName = "toRestaurantReference")
    OrderEntity toEntity(OrderModel order);

    @Mapping(target = "restaurantId", source = "restaurant.id")
    OrderModel toModel(OrderEntity order);

    OrderDishEntity toDishEntity(OrderDishModel orderDish);

    OrderDishModel toDishModel(OrderDishEntity orderDish);

    List<OrderModel> toModelList(List<OrderEntity> orders);

    @Named("toRestaurantReference")
    default RestaurantEntity toRestaurantReference(Long restaurantId) {
        return restaurantId == null ? null : RestaurantEntity.builder().id(restaurantId).build();
    }
}