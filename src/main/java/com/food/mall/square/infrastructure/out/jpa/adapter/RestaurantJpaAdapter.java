package com.food.mall.square.infrastructure.out.jpa.adapter;

import com.food.mall.square.domain.model.RestaurantModel;
import com.food.mall.square.domain.spi.persistence.IRestaurantPersistencePort;
import com.food.mall.square.infrastructure.out.jpa.entity.RestaurantEntity;
import com.food.mall.square.infrastructure.out.jpa.exception.RestaurantNotFoundException;
import com.food.mall.square.infrastructure.out.jpa.mapper.IRestaurantMapper;
import com.food.mall.square.infrastructure.out.jpa.repository.IRestaurantRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class RestaurantJpaAdapter implements IRestaurantPersistencePort {

    private static final String RESTAURANT_NOT_FOUND = "Resturante no existe";

    private final IRestaurantRepository restaurantRepository;
    private final IRestaurantMapper restaurantMapper;

    @Override
    public RestaurantModel createRestaurant(RestaurantModel restaurantModel) {
        RestaurantEntity restaurantEntity = restaurantRepository.save(restaurantMapper.toEntity(restaurantModel));
        return restaurantMapper.toModel(restaurantEntity);
    }

    @Override
    public RestaurantModel getRestaurantByNit(String nit) {
        RestaurantEntity restaurantEntity = restaurantRepository.findByNit(nit)
                .orElseThrow(() -> new RestaurantNotFoundException(RESTAURANT_NOT_FOUND));
        return restaurantMapper.toModel(restaurantEntity);
    }
}
