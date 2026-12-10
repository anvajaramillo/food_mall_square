package com.food.mall.square.infrastructure.out.jpa.adapter;

import com.food.mall.square.domain.model.PageModel;
import com.food.mall.square.domain.model.RestaurantModel;
import com.food.mall.square.domain.spi.persistence.IRestaurantPersistencePort;
import com.food.mall.square.infrastructure.out.jpa.entity.RestaurantEntity;
import com.food.mall.square.infrastructure.out.jpa.exception.RestaurantNotFoundException;
import com.food.mall.square.infrastructure.out.jpa.mapper.IRestaurantMapper;
import com.food.mall.square.infrastructure.out.jpa.repository.IRestaurantRepository;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@AllArgsConstructor
public class RestaurantJpaAdapter implements IRestaurantPersistencePort {

    private static final String RESTAURANT_NOT_FOUND = "Resturante no existe";

    private final IRestaurantRepository restaurantRepository;
    private final IRestaurantMapper restaurantMapper;
    private static final String NAME_FIELD = "name";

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

    @Override
    public PageModel<RestaurantModel> getRestaurants(int page, int size) {
        Sort byName = Sort.by(Sort.Order.asc(NAME_FIELD).ignoreCase());
        Slice<RestaurantEntity> restaurants = restaurantRepository.findAllBy(PageRequest.of(page - 1, size, byName));
        return PageModel.of(restaurantMapper.toModelList(restaurants.getContent()), page, size, restaurants.hasNext());
    }

    @Override
    public RestaurantModel getRestaurantById(Long id) {
        RestaurantEntity restaurantEntity = restaurantRepository.findById(id)
                .orElseThrow(() -> new RestaurantNotFoundException(RESTAURANT_NOT_FOUND));
        return restaurantMapper.toModel(restaurantEntity);
    }
}
