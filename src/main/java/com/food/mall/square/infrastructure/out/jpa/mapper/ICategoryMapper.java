package com.food.mall.square.infrastructure.out.jpa.mapper;

import com.food.mall.square.domain.model.CategoryModel;
import com.food.mall.square.infrastructure.out.jpa.entity.CategoryEntity;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR,
        unmappedSourcePolicy = ReportingPolicy.ERROR
)
public interface ICategoryMapper {

    CategoryEntity toEntity(CategoryModel category);
    CategoryModel toModel(CategoryEntity category);
}
