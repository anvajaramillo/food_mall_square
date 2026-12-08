package com.food.mall.square.infrastructure.out.jpa.mapper;

import com.food.mall.square.domain.model.RestaurantModel;
import com.food.mall.square.infrastructure.out.jpa.entity.RestaurantEntity;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR,
        unmappedSourcePolicy = ReportingPolicy.ERROR
)
public interface IRestaurantMapper {

    RestaurantEntity toEntity(RestaurantModel restaurant);

    RestaurantModel toModel(RestaurantEntity restaurant);

    List<RestaurantModel> toModelList(List<RestaurantEntity> restaurants);
}
