package com.food.mall.square.domain.usecase;

import com.food.mall.square.domain.api.ICategoryServicePort;
import com.food.mall.square.domain.api.IDishServicePort;
import com.food.mall.square.domain.api.IRestaurantServicePort;
import com.food.mall.square.domain.exception.NotRestaurantOwnerException;
import com.food.mall.square.domain.model.CategoryModel;
import com.food.mall.square.domain.model.DishModel;
import com.food.mall.square.domain.model.PageModel;
import com.food.mall.square.domain.model.RestaurantModel;
import com.food.mall.square.domain.spi.persistence.IDishPersistencePort;
import com.food.mall.square.domain.spi.security.IAuthenticatedUserPort;

import java.util.List;

public class DishUseCase implements IDishServicePort {

    private static final String NOT_RESTAURANT_OWNER_MESSAGE = "No eres el propietario de este restaurante";

    private final IDishPersistencePort dishPersistence;
    private final ICategoryServicePort categoryService;
    private final IRestaurantServicePort restaurantService;
    private final IAuthenticatedUserPort authenticatedUser;

    public DishUseCase(IDishPersistencePort dishPersistence,
                       ICategoryServicePort categoryService,
                       IRestaurantServicePort restaurantService,
                       IAuthenticatedUserPort authenticatedUser) {
        this.dishPersistence = dishPersistence;
        this.categoryService = categoryService;
        this.restaurantService = restaurantService;
        this.authenticatedUser = authenticatedUser;
    }

    @Override
    public DishModel createDish(DishModel dishModel) {
        RestaurantModel restaurantModel = restaurantService.getRestaurantByNit(dishModel.getRestaurant().getNit());
        validateIsRestaurantOwner(restaurantModel);
        CategoryModel categoryModel = categoryService.getCategoryByName(dishModel.getCategory().getName());
        dishModel.setCategory(categoryModel);
        dishModel.setRestaurant(restaurantModel);
        dishModel.setActive(true);
        return dishPersistence.createDish(dishModel);
    }

    @Override
    public DishModel updateDish(Long id, DishModel dishChanges) {
        DishModel currentDish = dishPersistence.getDishById(id);
        validateIsRestaurantOwner(currentDish.getRestaurant());
        applyChanges(currentDish, dishChanges);
        return dishPersistence.updateDish(currentDish);
    }

    @Override
    public DishModel changeDishStatus(Long id, Boolean active) {
        DishModel currentDish = dishPersistence.getDishById(id);
        validateIsRestaurantOwner(currentDish.getRestaurant());
        currentDish.setActive(active);
        return dishPersistence.updateDish(currentDish);
    }

    // Only the owner of the restaurant can create or modify its dishes
    private void validateIsRestaurantOwner(RestaurantModel restaurant) {
        if (!authenticatedUser.getAuthenticatedUserId().equals(restaurant.getOwnerId())) {
            throw new NotRestaurantOwnerException(NOT_RESTAURANT_OWNER_MESSAGE);
        }
    }

    // Only price and description can be modified; null means "keep current value"
    private void applyChanges(DishModel currentDish, DishModel dishChanges) {
        if (dishChanges.getPrice() != null) {
            currentDish.setPrice(dishChanges.getPrice());
        }
        if (dishChanges.getDescription() != null) {
            currentDish.setDescription(dishChanges.getDescription());
        }
    }

    // Client menu: only active dishes; categoryName is an optional filter
    @Override
    public PageModel<DishModel> getDishesByRestaurant(Long restaurantId, String categoryName, int page, int size) {
        // fails with 404 when the restaurant does not exist, instead of returning an empty menu
        restaurantService.getRestaurantById(restaurantId);
        if (categoryName == null || categoryName.isBlank()) {
            return dishPersistence.getActiveDishesByRestaurant(restaurantId, page, size);
        }
        // fails with 404 when the category does not exist
        CategoryModel category = categoryService.getCategoryByName(categoryName);
        return dishPersistence.getActiveDishesByRestaurantAndCategory(restaurantId, category.getId(), page, size);
    }

    @Override
    public List<Long> getActiveDishIdsByIdsAndRestaurant(List<Long> ids, Long restaurantId) {
        return dishPersistence.getActiveDishIdsByIdsAndRestaurant(ids, restaurantId);
    }
}