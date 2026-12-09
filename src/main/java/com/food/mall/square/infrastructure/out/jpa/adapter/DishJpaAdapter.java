package com.food.mall.square.infrastructure.out.jpa.adapter;

import com.food.mall.square.domain.model.DishModel;
import com.food.mall.square.domain.spi.persistence.IDishPersistencePort;
import com.food.mall.square.infrastructure.out.jpa.entity.DishEntity;
import com.food.mall.square.infrastructure.out.jpa.exception.DishNotFoundException;
import com.food.mall.square.infrastructure.out.jpa.mapper.IDishMapper;
import com.food.mall.square.infrastructure.out.jpa.repository.IDishRepository;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@AllArgsConstructor
public class DishJpaAdapter implements IDishPersistencePort {

    private static final String DISH_NOT_FOUND = "El plato no existe";
    private static final String NAME_FIELD = "name";

    private final IDishMapper dishMapper;
    private final IDishRepository dishRepository;

    @Override
    public DishModel createDish(DishModel dishModel) {
        DishEntity dishEntity = dishRepository.save(dishMapper.toEntity(dishModel));
        return dishMapper.toModel(dishEntity);
    }

    @Override
    public DishModel getDishById(Long id) {
        DishEntity dishEntity = dishRepository.findById(id)
                .orElseThrow(() -> new DishNotFoundException(DISH_NOT_FOUND));
        return dishMapper.toModel(dishEntity);
    }

    @Override
    public DishModel updateDish(DishModel dishModel) {
        DishEntity dishEntity = dishRepository.save(dishMapper.toEntity(dishModel));
        return dishMapper.toModel(dishEntity);
    }

    @Override
    public List<DishModel> getActiveDishesByRestaurant(Long restaurantId, int page, int size) {
        Sort byName = Sort.by(Sort.Order.asc(NAME_FIELD).ignoreCase());
        return dishMapper.toModelList(dishRepository.findAllByRestaurantIdAndActiveTrue(restaurantId,
                PageRequest.of(page - 1, size, byName)));
    }

    @Override
    public List<DishModel> getActiveDishesByRestaurantAndCategory(Long restaurantId, Long categoryId,
                                                                  int page, int size) {
        Sort byName = Sort.by(Sort.Order.asc(NAME_FIELD).ignoreCase());
        return dishMapper.toModelList(dishRepository.findAllByRestaurantIdAndCategoryIdAndActiveTrue(
                restaurantId, categoryId, PageRequest.of(page - 1, size, byName)));
    }

    @Override
    public List<Long> getActiveDishIdsByIdsAndRestaurant(List<Long> ids, Long restaurantId) {
        return dishRepository.findActiveIdsByIdsAndRestaurant(ids, restaurantId);
    }
}
