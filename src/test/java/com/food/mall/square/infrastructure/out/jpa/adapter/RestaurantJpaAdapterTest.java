package com.food.mall.square.infrastructure.out.jpa.adapter;

import com.food.mall.square.domain.model.RestaurantModel;
import com.food.mall.square.domain.model.builder.RestaurantModelTestBuilder;
import com.food.mall.square.infrastructure.out.jpa.entity.RestaurantEntity;
import com.food.mall.square.infrastructure.out.jpa.entity.builder.RestaurantEntityTestBuilder;
import com.food.mall.square.infrastructure.out.jpa.exception.RestaurantNotFoundException;
import com.food.mall.square.infrastructure.out.jpa.mapper.IRestaurantMapper;
import com.food.mall.square.infrastructure.out.jpa.repository.IRestaurantRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RestaurantJpaAdapterTest {

    private static final Long GENERATED_ID = 1L;
    private static final String DUPLICATE_NIT_MESSAGE = "duplicate key value violates unique constraint on nit";

    private static final String RESTAURANT_NIT = "900123456";
    private static final String NON_EXISTENT_NIT = "111111111";
    private static final String RESTAURANT_NOT_FOUND_MESSAGE = "Resturante no existe";

    @Mock
    private IRestaurantRepository restaurantRepository;
    @Mock
    private IRestaurantMapper restaurantMapper;
    @InjectMocks
    private RestaurantJpaAdapter restaurantJpaAdapter;

    private static final RestaurantModel restaurantToSave = RestaurantModelTestBuilder.aNewRestaurant().build();
    private static final RestaurantModel savedRestaurant = RestaurantModelTestBuilder.aRestaurant().withId(GENERATED_ID).build();
    private static final RestaurantEntity entityToSave = RestaurantEntityTestBuilder.aNewRestaurant().build();
    private static final RestaurantEntity savedEntity = RestaurantEntityTestBuilder.aRestaurant().withId(GENERATED_ID).build();

    @Test
    void createRestaurantShouldSaveAndReturnMappedModel() {
        when(restaurantMapper.toEntity(restaurantToSave)).thenReturn(entityToSave);
        when(restaurantRepository.save(entityToSave)).thenReturn(savedEntity);
        when(restaurantMapper.toModel(savedEntity)).thenReturn(savedRestaurant);

        RestaurantModel result = restaurantJpaAdapter.createRestaurant(restaurantToSave);

        assertSame(savedRestaurant, result);
        assertEquals(GENERATED_ID, result.getId());
        assertEquals(restaurantToSave.getNit(), result.getNit());
        assertEquals(restaurantToSave.getOwnerId(), result.getOwnerId());

        // Verifies the flow: model -> entity -> save -> model
        InOrder order = inOrder(restaurantMapper, restaurantRepository);
        order.verify(restaurantMapper).toEntity(restaurantToSave);
        order.verify(restaurantRepository).save(entityToSave);
        order.verify(restaurantMapper).toModel(savedEntity);
    }

    @Test
    void createRestaurantShouldPropagateExceptionWhenNitIsDuplicated() {
        when(restaurantMapper.toEntity(restaurantToSave)).thenReturn(entityToSave);
        when(restaurantRepository.save(entityToSave))
                .thenThrow(new DataIntegrityViolationException(DUPLICATE_NIT_MESSAGE));

        assertThrows(DataIntegrityViolationException.class,
                () -> restaurantJpaAdapter.createRestaurant(restaurantToSave));

        verify(restaurantMapper, never()).toModel(any());
    }

    @Test
    void getRestaurantByNitShouldReturnMappedModelWhenRestaurantExists() {
        when(restaurantRepository.findByNit(RESTAURANT_NIT)).thenReturn(Optional.of(savedEntity));
        when(restaurantMapper.toModel(savedEntity)).thenReturn(savedRestaurant);

        RestaurantModel result = restaurantJpaAdapter.getRestaurantByNit(RESTAURANT_NIT);

        assertSame(savedRestaurant, result);
        verify(restaurantRepository).findByNit(RESTAURANT_NIT);
    }

    @Test
    void getRestaurantByNitShouldThrowRestaurantNotFoundExceptionWhenNitDoesNotExist() {
        when(restaurantRepository.findByNit(NON_EXISTENT_NIT)).thenReturn(Optional.empty());

        RestaurantNotFoundException exception = assertThrows(RestaurantNotFoundException.class,
                () -> restaurantJpaAdapter.getRestaurantByNit(NON_EXISTENT_NIT));

        assertEquals(RESTAURANT_NOT_FOUND_MESSAGE, exception.getMessage());
        verify(restaurantMapper, never()).toModel(any());
    }
}