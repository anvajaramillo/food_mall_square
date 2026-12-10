package com.food.mall.square.application.mapper;

import com.food.mall.square.application.dto.request.RestaurantRequestDto;
import com.food.mall.square.application.dto.response.RestaurantResponseDto;
import com.food.mall.square.domain.model.RestaurantModel;
import org.mapstruct.IterableMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE,
        unmappedSourcePolicy = ReportingPolicy.IGNORE)
public interface IRestaurantDtoMapper extends IPageDtoMapper {

    RestaurantModel toModel(RestaurantRequestDto restaurant);

    RestaurantResponseDto toResponse(RestaurantModel restaurant);

    // Restaurant list (HU9): only id, name and urlLogo; the rest stay null and are not serialized
    @Named("toSummaryResponse")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "nit", ignore = true)
    @Mapping(target = "address", ignore = true)
    @Mapping(target = "phoneNumber", ignore = true)
    @Mapping(target = "ownerId", ignore = true)
    RestaurantResponseDto toSummaryResponse(RestaurantModel restaurant);

    @IterableMapping(qualifiedByName = "toSummaryResponse")
    List<RestaurantResponseDto> toSummaryResponseList(List<RestaurantModel> restaurants);
}