package com.food.mall.square.domain.usecase;

import com.food.mall.square.domain.api.ICategoryServicePort;
import com.food.mall.square.domain.api.IRestaurantServicePort;
import com.food.mall.square.domain.model.CategoryModel;
import com.food.mall.square.domain.model.DishModel;
import com.food.mall.square.domain.model.RestaurantModel;
import com.food.mall.square.domain.model.builder.CategoryModelTestBuilder;
import com.food.mall.square.domain.model.builder.DishModelTestBuilder;
import com.food.mall.square.domain.model.builder.RestaurantModelTestBuilder;
import com.food.mall.square.domain.spi.persistence.IDishPersistencePort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DishUseCaseTest {

    private static final String CATEGORY_NAME = "PLATOS_FUERTES";
    private static final String RESTAURANT_NIT = "900123456";

    @Mock
    private IDishPersistencePort dishPersistence;
    @Mock
    private ICategoryServicePort categoryService;
    @Mock
    private IRestaurantServicePort restaurantService;
    @InjectMocks
    private DishUseCase dishUseCase;

    private final CategoryModel category = CategoryModelTestBuilder.aCategory().build();
    private final RestaurantModel restaurant = RestaurantModelTestBuilder.aRestaurant().build();
    private final DishModel savedDish = DishModelTestBuilder.aDish().build();

    @Test
    void createDishShouldResolveCategoryAndRestaurantSetActiveAndPersist() {
        DishModel newDish = DishModelTestBuilder.aNewDish().build();
        when(categoryService.getCategoryByName(CATEGORY_NAME)).thenReturn(category);
        when(restaurantService.getRestaurantByNit(RESTAURANT_NIT)).thenReturn(restaurant);
        when(dishPersistence.createDish(any(DishModel.class))).thenReturn(savedDish);

        DishModel result = dishUseCase.createDish(newDish);

        assertSame(savedDish, result);

        ArgumentCaptor<DishModel> captor = ArgumentCaptor.forClass(DishModel.class);
        verify(dishPersistence).createDish(captor.capture());
        DishModel persisted = captor.getValue();
        assertSame(category, persisted.getCategory());
        assertSame(restaurant, persisted.getRestaurant());
        assertTrue(persisted.getActive());
        assertEquals(newDish.getName(), persisted.getName());
        assertEquals(newDish.getPrice(), persisted.getPrice());
    }

    @Test
    void createDishShouldNotPersistWhenCategoryDoesNotExist() {
        DishModel newDish = DishModelTestBuilder.aNewDish().build();
        RuntimeException notFound = new RuntimeException("category not found");
        when(categoryService.getCategoryByName(CATEGORY_NAME)).thenThrow(notFound);

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> dishUseCase.createDish(newDish));

        assertSame(notFound, thrown);
        verifyNoInteractions(restaurantService, dishPersistence);
    }

    @Test
    void createDishShouldNotPersistWhenRestaurantDoesNotExist() {
        DishModel newDish = DishModelTestBuilder.aNewDish().build();
        RuntimeException notFound = new RuntimeException("restaurant not found");
        when(categoryService.getCategoryByName(CATEGORY_NAME)).thenReturn(category);
        when(restaurantService.getRestaurantByNit(RESTAURANT_NIT)).thenThrow(notFound);

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> dishUseCase.createDish(newDish));

        assertSame(notFound, thrown);
        verify(dishPersistence, never()).createDish(any());
    }
}