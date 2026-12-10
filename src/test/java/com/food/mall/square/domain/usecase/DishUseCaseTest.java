package com.food.mall.square.domain.usecase;

import com.food.mall.square.domain.api.ICategoryServicePort;
import com.food.mall.square.domain.api.IRestaurantServicePort;
import com.food.mall.square.domain.exception.NotRestaurantOwnerException;
import com.food.mall.square.domain.model.CategoryModel;
import com.food.mall.square.domain.model.DishModel;
import com.food.mall.square.domain.model.PageModel;
import com.food.mall.square.domain.model.RestaurantModel;
import com.food.mall.square.domain.model.builder.CategoryModelTestBuilder;
import com.food.mall.square.domain.model.builder.DishModelTestBuilder;
import com.food.mall.square.domain.model.builder.RestaurantModelTestBuilder;
import com.food.mall.square.domain.spi.persistence.IDishPersistencePort;
import com.food.mall.square.domain.spi.security.IAuthenticatedUserPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.inOrder;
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
    // same owner as RestaurantModelTestBuilder.aRestaurant()
    private static final Long OWNER_ID = 2L;
    private static final Long OTHER_OWNER_ID = 99L;
    private static final String NOT_RESTAURANT_OWNER_MESSAGE = "No eres el propietario de este restaurante";
    private static final Long RESTAURANT_ID = 15L;
    private static final int PAGE = 1;
    private static final int PAGE_SIZE = 10;

    @Mock
    private IDishPersistencePort dishPersistence;
    @Mock
    private ICategoryServicePort categoryService;
    @Mock
    private IRestaurantServicePort restaurantService;
    @Mock
    private IAuthenticatedUserPort authenticatedUser;
    @InjectMocks
    private DishUseCase dishUseCase;

    // and JUnit creates a new test instance per method, so each test gets fresh copies
    private final CategoryModel category = CategoryModelTestBuilder.aCategory().build();
    private final RestaurantModel restaurant = RestaurantModelTestBuilder.aRestaurant().build();
    private final DishModel savedDish = DishModelTestBuilder.aDish().build();
    private final DishModel newDish = DishModelTestBuilder.aNewDish().build();
    private final DishModel dbDish = DishModelTestBuilder.aDish().build();

    // ---------- Create dish ----------

    @Test
    void createDishShouldResolveCategoryAndRestaurantSetActiveAndPersist() {
        when(restaurantService.getRestaurantByNit(RESTAURANT_NIT)).thenReturn(restaurant);
        when(authenticatedUser.getAuthenticatedUserId()).thenReturn(OWNER_ID);
        when(categoryService.getCategoryByName(CATEGORY_NAME)).thenReturn(category);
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
    void createDishShouldThrowNotRestaurantOwnerWhenUserIsNotTheOwner() {
        when(restaurantService.getRestaurantByNit(RESTAURANT_NIT)).thenReturn(restaurant);
        when(authenticatedUser.getAuthenticatedUserId()).thenReturn(OTHER_OWNER_ID);

        NotRestaurantOwnerException thrown = assertThrows(NotRestaurantOwnerException.class,
                () -> dishUseCase.createDish(newDish));

        assertEquals(NOT_RESTAURANT_OWNER_MESSAGE, thrown.getMessage());
        // ownership is checked before looking up the category
        verifyNoInteractions(categoryService, dishPersistence);
    }

    @Test
    void createDishShouldNotPersistWhenCategoryDoesNotExist() {
        RuntimeException notFound = new RuntimeException("category not found");
        when(restaurantService.getRestaurantByNit(RESTAURANT_NIT)).thenReturn(restaurant);
        when(authenticatedUser.getAuthenticatedUserId()).thenReturn(OWNER_ID);
        when(categoryService.getCategoryByName(CATEGORY_NAME)).thenThrow(notFound);

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> dishUseCase.createDish(newDish));

        assertSame(notFound, thrown);
        verifyNoInteractions(dishPersistence);
    }

    @Test
    void createDishShouldNotPersistWhenRestaurantDoesNotExist() {
        RuntimeException notFound = new RuntimeException("restaurant not found");
        when(restaurantService.getRestaurantByNit(RESTAURANT_NIT)).thenThrow(notFound);

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> dishUseCase.createDish(newDish));

        assertSame(notFound, thrown);
        verifyNoInteractions(authenticatedUser, categoryService, dishPersistence);
    }

    // ---------- Update dish ----------

    @Test
    void updateDishShouldPersistDbDishWithOnlyPriceAndDescriptionChanged() {
        DishModel changes = DishModel.builder().price(NEW_PRICE).description(NEW_DESCRIPTION).build();
        DishModel expected = DishModelTestBuilder.aDish()
                .withPrice(NEW_PRICE)
                .withDescription(NEW_DESCRIPTION)
                .build();
        givenDbDishOwnedByAuthenticatedUser();

        dishUseCase.updateDish(DISH_ID, changes);

        DishModel persisted = capturePersistedDish();
        assertSame(dbDish, persisted);
        assertThat(persisted).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void updateDishShouldPersistDbDishWithOnlyPriceChanged() {
        DishModel changes = DishModel.builder().price(NEW_PRICE).build();
        DishModel expected = DishModelTestBuilder.aDish().withPrice(NEW_PRICE).build();
        givenDbDishOwnedByAuthenticatedUser();

        dishUseCase.updateDish(DISH_ID, changes);

        assertThat(capturePersistedDish()).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void updateDishShouldPersistDbDishWithOnlyDescriptionChanged() {
        DishModel changes = DishModel.builder().description(NEW_DESCRIPTION).build();
        DishModel expected = DishModelTestBuilder.aDish().withDescription(NEW_DESCRIPTION).build();
        givenDbDishOwnedByAuthenticatedUser();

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
        givenDbDishOwnedByAuthenticatedUser();

        dishUseCase.updateDish(DISH_ID, changes);

        assertThat(capturePersistedDish()).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void updateDishShouldThrowNotRestaurantOwnerWhenUserIsNotTheOwner() {
        DishModel changes = DishModel.builder().price(NEW_PRICE).build();
        DishModel unchanged = DishModelTestBuilder.aDish().build();
        when(dishPersistence.getDishById(DISH_ID)).thenReturn(dbDish);
        when(authenticatedUser.getAuthenticatedUserId()).thenReturn(OTHER_OWNER_ID);

        NotRestaurantOwnerException thrown = assertThrows(NotRestaurantOwnerException.class,
                () -> dishUseCase.updateDish(DISH_ID, changes));

        assertEquals(NOT_RESTAURANT_OWNER_MESSAGE, thrown.getMessage());
        verify(dishPersistence, never()).updateDish(any());
        // the changes are not applied before checking the owner
        assertThat(dbDish).usingRecursiveComparison().isEqualTo(unchanged);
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
        verifyNoInteractions(categoryService, restaurantService, authenticatedUser);
    }

    // ---------- Change dish status ----------

    @Test
    void changeDishStatusShouldPersistDbDishWithOnlyActiveChangedToFalse() {
        DishModel expected = DishModelTestBuilder.aDish().withActive(false).build();
        givenDbDishOwnedByAuthenticatedUser();
        when(dishPersistence.updateDish(dbDish)).thenReturn(dbDish);

        DishModel result = dishUseCase.changeDishStatus(DISH_ID, false);

        assertSame(dbDish, result);
        DishModel persisted = capturePersistedDish();
        assertSame(dbDish, persisted);
        assertThat(persisted).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void changeDishStatusShouldThrowNotRestaurantOwnerWhenUserIsNotTheOwner() {
        DishModel unchanged = DishModelTestBuilder.aDish().build();
        when(dishPersistence.getDishById(DISH_ID)).thenReturn(dbDish);
        when(authenticatedUser.getAuthenticatedUserId()).thenReturn(OTHER_OWNER_ID);

        NotRestaurantOwnerException thrown = assertThrows(NotRestaurantOwnerException.class,
                () -> dishUseCase.changeDishStatus(DISH_ID, false));

        assertEquals(NOT_RESTAURANT_OWNER_MESSAGE, thrown.getMessage());
        verify(dishPersistence, never()).updateDish(any());
        // the status is not changed before checking the owner
        assertThat(dbDish).usingRecursiveComparison().isEqualTo(unchanged);
    }

    @Test
    void changeDishStatusShouldNotPersistWhenDishDoesNotExist() {
        RuntimeException notFound = new RuntimeException("dish not found");
        when(dishPersistence.getDishById(DISH_ID)).thenThrow(notFound);

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> dishUseCase.changeDishStatus(DISH_ID, false));

        assertSame(notFound, thrown);
        verify(dishPersistence, never()).updateDish(any());
        verifyNoInteractions(authenticatedUser, categoryService, restaurantService);
    }

    // ---------- Get dishes by restaurant ----------

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void getDishesByRestaurantShouldNotFilterByCategoryWhenCategoryIsBlank(String categoryName) {
        PageModel<DishModel> dishesPage = PageModel.of(List.of(savedDish), PAGE, PAGE_SIZE, false);
        when(dishPersistence.getActiveDishesByRestaurant(RESTAURANT_ID, PAGE, PAGE_SIZE)).thenReturn(dishesPage);

        PageModel<DishModel> result = dishUseCase.getDishesByRestaurant(RESTAURANT_ID, categoryName, PAGE, PAGE_SIZE);

        assertSame(dishesPage, result);
        verify(restaurantService).getRestaurantById(RESTAURANT_ID);
        verifyNoInteractions(categoryService);
        verify(dishPersistence, never()).getActiveDishesByRestaurantAndCategory(any(), any(), anyInt(), anyInt());
    }

    @Test
    void getDishesByRestaurantShouldFilterByCategoryIdWhenCategoryIsSent() {
        PageModel<DishModel> dishesPage = PageModel.of(List.of(savedDish), PAGE, PAGE_SIZE, false);
        when(categoryService.getCategoryByName(CATEGORY_NAME)).thenReturn(category);
        when(dishPersistence.getActiveDishesByRestaurantAndCategory(RESTAURANT_ID, category.getId(), PAGE, PAGE_SIZE))
                .thenReturn(dishesPage);

        PageModel<DishModel> result = dishUseCase.getDishesByRestaurant(RESTAURANT_ID, CATEGORY_NAME, PAGE, PAGE_SIZE);

        assertSame(dishesPage, result);
        // restaurant is validated before resolving the category
        InOrder order = inOrder(restaurantService, categoryService, dishPersistence);
        order.verify(restaurantService).getRestaurantById(RESTAURANT_ID);
        order.verify(categoryService).getCategoryByName(CATEGORY_NAME);
        order.verify(dishPersistence).getActiveDishesByRestaurantAndCategory(RESTAURANT_ID, category.getId(),
                PAGE, PAGE_SIZE);
        verify(dishPersistence, never()).getActiveDishesByRestaurant(any(), anyInt(), anyInt());
    }

    @Test
    void getDishesByRestaurantShouldNotQueryDishesWhenRestaurantDoesNotExist() {
        RuntimeException notFound = new RuntimeException("restaurant not found");
        when(restaurantService.getRestaurantById(RESTAURANT_ID)).thenThrow(notFound);

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> dishUseCase.getDishesByRestaurant(RESTAURANT_ID, CATEGORY_NAME, PAGE, PAGE_SIZE));

        assertSame(notFound, thrown);
        verifyNoInteractions(categoryService, dishPersistence);
    }

    @Test
    void getDishesByRestaurantShouldNotQueryDishesWhenCategoryDoesNotExist() {
        RuntimeException notFound = new RuntimeException("category not found");
        when(categoryService.getCategoryByName(CATEGORY_NAME)).thenThrow(notFound);

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> dishUseCase.getDishesByRestaurant(RESTAURANT_ID, CATEGORY_NAME, PAGE, PAGE_SIZE));

        assertSame(notFound, thrown);
        verifyNoInteractions(dishPersistence);
    }

    // ---------- Active dish ids (used by orders) ----------

    @Test
    void getActiveDishIdsByIdsAndRestaurantShouldDelegateToPersistence() {
        List<Long> requestedIds = List.of(1L, 2L, 3L);
        List<Long> validIds = List.of(1L, 2L);
        when(dishPersistence.getActiveDishIdsByIdsAndRestaurant(requestedIds, RESTAURANT_ID)).thenReturn(validIds);

        List<Long> result = dishUseCase.getActiveDishIdsByIdsAndRestaurant(requestedIds, RESTAURANT_ID);

        assertSame(validIds, result);
    }

    // ---------- Helpers ----------

    private void givenDbDishOwnedByAuthenticatedUser() {
        when(dishPersistence.getDishById(DISH_ID)).thenReturn(dbDish);
        when(authenticatedUser.getAuthenticatedUserId()).thenReturn(OWNER_ID);
    }

    // Returns the DishModel the use case sent to persistence.updateDish(...)
    private DishModel capturePersistedDish() {
        ArgumentCaptor<DishModel> captor = ArgumentCaptor.forClass(DishModel.class);
        verify(dishPersistence).updateDish(captor.capture());
        return captor.getValue();
    }
}