package com.food.mall.square.infrastructure.out.jpa.adapter;

import com.food.mall.square.domain.model.DishModel;
import com.food.mall.square.domain.spi.persistence.IDishPersistencePort;
import com.food.mall.square.infrastructure.out.jpa.entity.DishEntity;
import com.food.mall.square.infrastructure.out.jpa.mapper.IDishMapper;
import com.food.mall.square.infrastructure.out.jpa.repository.IDishRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class DishJpaAdapter implements IDishPersistencePort {

    private final IDishMapper dishMapper;
    private final IDishRepository dishRepository;

    @Override
    public DishModel createDish(DishModel dishModel) {
        DishEntity dishEntity = dishRepository.save(dishMapper.toEntity(dishModel));
        return dishMapper.toModel(dishEntity);
    }
}
