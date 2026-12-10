package com.food.mall.square.application.mapper;

import com.food.mall.square.application.dto.request.DishRequestDto;
import com.food.mall.square.application.dto.request.DishUpdateRequestDto;
import com.food.mall.square.application.dto.response.DishResponseDto;
import com.food.mall.square.domain.model.DishModel;
import org.mapstruct.IterableMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE,
        unmappedSourcePolicy = ReportingPolicy.IGNORE)
public interface IDishDtoMapper extends IPageDtoMapper {

    // the use case loads the full objects from the DB
    @Mapping(target = "restaurant.nit", source = "restaurantNit")
    @Mapping(target = "category.name", source = "categoryName")
    DishModel toModel(DishRequestDto dish);

    @Mapping(target = "restaurantNit", source = "restaurant.nit")
    @Mapping(target = "restaurantName", source = "restaurant.name")
    @Mapping(target = "categoryName", source = "category.name")
    DishResponseDto toResponse(DishModel dish);

    DishModel toModel(DishUpdateRequestDto dish);

    @Named("toMenuResponse")
    @Mapping(target = "categoryName", source = "category.name")
    @Mapping(target = "restaurantName", source = "restaurant.name")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "restaurantNit", ignore = true)
    DishResponseDto toMenuResponse(DishModel dish);

    @IterableMapping(qualifiedByName = "toMenuResponse")
    List<DishResponseDto> toMenuResponseList(List<DishModel> dishes);
}