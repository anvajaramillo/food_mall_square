package com.food.mall.square.infrastructure.out.jpa.mapper;

import com.food.mall.square.domain.model.DishModel;
import com.food.mall.square.infrastructure.out.jpa.entity.DishEntity;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR,
        unmappedSourcePolicy = ReportingPolicy.ERROR
)
public interface IDishMapper {

    DishEntity toEntity(DishModel dish);

    DishModel toModel(DishEntity entity);

    List<DishModel> toModelList(List<DishEntity> entities);
}
