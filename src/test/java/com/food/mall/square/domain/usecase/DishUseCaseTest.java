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

import static org.assertj.core.api.Assertions.assertThat;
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
    private static final Long DISH_ID = 1L;
    private static final Integer NEW_PRICE = 35000;
    private static final String NEW_DESCRIPTION = "Bandeja paisa tradicional con plátano maduro";

    @Mock
    private IDishPersistencePort dishPersistence;
    @Mock
    private ICategoryServicePort categoryService;
    @Mock
    private IRestaurantServicePort restaurantService;
    @InjectMocks
    private DishUseCase dishUseCase;

    // and JUnit creates a new test instance per method, so each test gets fresh copies
    private final CategoryModel category = CategoryModelTestBuilder.aCategory().build();
    private final RestaurantModel restaurant = RestaurantModelTestBuilder.aRestaurant().build();
    private final DishModel savedDish = DishModelTestBuilder.aDish().build();
    private final DishModel newDish = DishModelTestBuilder.aNewDish().build();
    private final DishModel dbDish = DishModelTestBuilder.aDish().build();

    @Test
    void createDishShouldResolveCategoryAndRestaurantSetActiveAndPersist() {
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
        RuntimeException notFound = new RuntimeException("category not found");
        when(categoryService.getCategoryByName(CATEGORY_NAME)).thenThrow(notFound);

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> dishUseCase.createDish(newDish));

        assertSame(notFound, thrown);
        verifyNoInteractions(restaurantService, dishPersistence);
    }

    @Test
    void createDishShouldNotPersistWhenRestaurantDoesNotExist() {
        RuntimeException notFound = new RuntimeException("restaurant not found");
        when(categoryService.getCategoryByName(CATEGORY_NAME)).thenReturn(category);
        when(restaurantService.getRestaurantByNit(RESTAURANT_NIT)).thenThrow(notFound);

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> dishUseCase.createDish(newDish));

        assertSame(notFound, thrown);
        verify(dishPersistence, never()).createDish(any());
    }

    @Test
    void updateDishShouldPersistDbDishWithOnlyPriceAndDescriptionChanged() {
        DishModel changes = DishModel.builder().price(NEW_PRICE).description(NEW_DESCRIPTION).build();
        DishModel expected = DishModelTestBuilder.aDish()
                .withPrice(NEW_PRICE)
                .withDescription(NEW_DESCRIPTION)
                .build();
        when(dishPersistence.getDishById(DISH_ID)).thenReturn(dbDish);

        dishUseCase.updateDish(DISH_ID, changes);

        DishModel persisted = capturePersistedDish();
        assertSame(dbDish, persisted);
        assertThat(persisted).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void updateDishShouldPersistDbDishWithOnlyPriceChanged() {
        DishModel changes = DishModel.builder().price(NEW_PRICE).build();
        DishModel expected = DishModelTestBuilder.aDish().withPrice(NEW_PRICE).build();
        when(dishPersistence.getDishById(DISH_ID)).thenReturn(dbDish);

        dishUseCase.updateDish(DISH_ID, changes);

        assertThat(capturePersistedDish()).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void updateDishShouldPersistDbDishWithOnlyDescriptionChanged() {
        DishModel changes = DishModel.builder().description(NEW_DESCRIPTION).build();
        DishModel expected = DishModelTestBuilder.aDish().withDescription(NEW_DESCRIPTION).build();
        when(dishPersistence.getDishById(DISH_ID)).thenReturn(dbDish);

        dishUseCase.updateDish(DISH_ID, changes);

        assertThat(capturePersistedDish()).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void updateDishShouldIgnoreNonModifiableFieldsSentInChanges() {
        DishModel changes = DishModel.builder()
                .id(99L)
                .name("Otro nombre")
                .price(NEW_PRICE)
                .description(NEW_DESCRIPTION)
                .urlImage("https://otra.com/img.png")
                .active(false)
                .category(CategoryModelTestBuilder.aCategory().withId(99L).withName("POSTRES").build())
                .restaurant(RestaurantModelTestBuilder.aRestaurant().withId(99L).withNit("111111111").build())
                .build();
        DishModel expected = DishModelTestBuilder.aDish()
                .withPrice(NEW_PRICE)
                .withDescription(NEW_DESCRIPTION)
                .build();
        when(dishPersistence.getDishById(DISH_ID)).thenReturn(dbDish);

        dishUseCase.updateDish(DISH_ID, changes);

        assertThat(capturePersistedDish()).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void updateDishShouldNotPersistWhenDishDoesNotExist() {
        RuntimeException notFound = new RuntimeException("dish not found");
        DishModel changes = DishModel.builder().price(NEW_PRICE).build();
        when(dishPersistence.getDishById(DISH_ID)).thenThrow(notFound);

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> dishUseCase.updateDish(DISH_ID, changes));

        assertSame(notFound, thrown);
        verify(dishPersistence, never()).updateDish(any());
        verifyNoInteractions(categoryService, restaurantService);
    }

    // Returns the DishModel the use case sent to persistence.updateDish(...)
    private DishModel capturePersistedDish() {
        ArgumentCaptor<DishModel> captor = ArgumentCaptor.forClass(DishModel.class);
        verify(dishPersistence).updateDish(captor.capture());
        return captor.getValue();
    }
}