package com.food.mall.square.infrastructure.out.jpa.adapter;

import com.food.mall.square.domain.model.DishModel;
import com.food.mall.square.domain.model.builder.DishModelTestBuilder;
import com.food.mall.square.infrastructure.out.jpa.entity.DishEntity;
import com.food.mall.square.infrastructure.out.jpa.entity.builder.DishEntityTestBuilder;
import com.food.mall.square.infrastructure.out.jpa.exception.DishNotFoundException;
import com.food.mall.square.infrastructure.out.jpa.mapper.IDishMapper;
import com.food.mall.square.infrastructure.out.jpa.repository.IDishRepository;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DishJpaAdapterTest {

    private static final Long GENERATED_ID = 1L;
    private static final Long NON_EXISTENT_ID = 999L;
    private static final Integer UPDATED_PRICE = 35000;
    private static final String DISH_NOT_FOUND_MESSAGE = "El plato no existe";

    @Mock
    private IDishMapper dishMapper;
    @Mock
    private IDishRepository dishRepository;
    @InjectMocks
    private DishJpaAdapter dishJpaAdapter;

    // Dish ready to persist: full category and restaurant, active already set by the use case
    private static final DishModel dishToSave = DishModelTestBuilder.aDish().withId(null).build();
    private static final DishModel savedDish = DishModelTestBuilder.aDish().withId(GENERATED_ID).build();
    private static final DishEntity entityToSave = DishEntityTestBuilder.aNewDish().build();
    private static final DishEntity savedEntity = DishEntityTestBuilder.aDish().withId(GENERATED_ID).build();
    private static final DishModel dishToUpdate = DishModelTestBuilder.aDish().withPrice(UPDATED_PRICE).build();
    private static final DishEntity entityToUpdate = DishEntityTestBuilder.aDish().withPrice(UPDATED_PRICE).build();

    @Test
    void createDishShouldSaveAndReturnMappedModel() {
        when(dishMapper.toEntity(dishToSave)).thenReturn(entityToSave);
        when(dishRepository.save(entityToSave)).thenReturn(savedEntity);
        when(dishMapper.toModel(savedEntity)).thenReturn(savedDish);

        DishModel result = dishJpaAdapter.createDish(dishToSave);

        assertSame(savedDish, result);
        assertEquals(GENERATED_ID, result.getId());
        assertTrue(result.getActive());

        // Verifies the flow: model -> entity -> save -> model
        InOrder order = inOrder(dishMapper, dishRepository);
        order.verify(dishMapper).toEntity(dishToSave);
        order.verify(dishRepository).save(entityToSave);
        order.verify(dishMapper).toModel(savedEntity);
    }

    @Test
    void createDishShouldPropagateExceptionWhenSaveFails() {
        when(dishMapper.toEntity(dishToSave)).thenReturn(entityToSave);
        when(dishRepository.save(entityToSave))
                .thenThrow(new DataIntegrityViolationException("null value in column active"));

        assertThrows(DataIntegrityViolationException.class,
                () -> dishJpaAdapter.createDish(dishToSave));

        verify(dishMapper, never()).toModel(any());
    }

    @Test
    void getDishByIdShouldReturnMappedModelWhenDishExists() {
        when(dishRepository.findById(GENERATED_ID)).thenReturn(Optional.of(savedEntity));
        when(dishMapper.toModel(savedEntity)).thenReturn(savedDish);

        DishModel result = dishJpaAdapter.getDishById(GENERATED_ID);

        assertSame(savedDish, result);
        verify(dishRepository).findById(GENERATED_ID);
        verify(dishMapper).toModel(savedEntity);
    }

    @Test
    void getDishByIdShouldThrowDishNotFoundExceptionWhenDishDoesNotExist() {
        when(dishRepository.findById(NON_EXISTENT_ID)).thenReturn(Optional.empty());

        DishNotFoundException exception = assertThrows(DishNotFoundException.class,
                () -> dishJpaAdapter.getDishById(NON_EXISTENT_ID));

        assertEquals(DISH_NOT_FOUND_MESSAGE, exception.getMessage());
        verify(dishMapper, never()).toModel(any());
    }

    @Test
    void updateDishShouldSaveExistingEntityAndReturnMappedModel() {
        when(dishMapper.toEntity(dishToUpdate)).thenReturn(entityToUpdate);
        when(dishRepository.save(entityToUpdate)).thenReturn(entityToUpdate);
        when(dishMapper.toModel(entityToUpdate)).thenReturn(dishToUpdate);

        DishModel result = dishJpaAdapter.updateDish(dishToUpdate);

        assertSame(dishToUpdate, result);
        assertEquals(GENERATED_ID, result.getId());
        assertEquals(UPDATED_PRICE, result.getPrice());

        // The entity sent to save keeps its id, so JPA performs an UPDATE
        InOrder order = inOrder(dishMapper, dishRepository);
        order.verify(dishMapper).toEntity(dishToUpdate);
        order.verify(dishRepository).save(entityToUpdate);
        order.verify(dishMapper).toModel(entityToUpdate);
    }

    @Test
    void updateDishShouldPropagateExceptionWhenSaveFails() {
        when(dishMapper.toEntity(dishToUpdate)).thenReturn(entityToUpdate);
        when(dishRepository.save(entityToUpdate))
                .thenThrow(new DataIntegrityViolationException("constraint violation"));

        assertThrows(DataIntegrityViolationException.class,
                () -> dishJpaAdapter.updateDish(dishToUpdate));

        verify(dishMapper, never()).toModel(any());
    }
}