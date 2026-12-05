package com.food.mall.square.infrastructure.out.jpa.adapter;

import com.food.mall.square.domain.model.DishModel;
import com.food.mall.square.domain.model.builder.DishModelTestBuilder;
import com.food.mall.square.infrastructure.out.jpa.entity.DishEntity;
import com.food.mall.square.infrastructure.out.jpa.entity.builder.DishEntityTestBuilder;
import com.food.mall.square.infrastructure.out.jpa.mapper.IDishMapper;
import com.food.mall.square.infrastructure.out.jpa.repository.IDishRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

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
}