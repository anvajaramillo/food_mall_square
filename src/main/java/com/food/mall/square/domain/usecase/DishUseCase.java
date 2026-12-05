package com.food.mall.square.domain.usecase;

import com.food.mall.square.domain.api.ICategoryServicePort;
import com.food.mall.square.domain.api.IDishServicePort;
import com.food.mall.square.domain.api.IRestaurantServicePort;
import com.food.mall.square.domain.model.CategoryModel;
import com.food.mall.square.domain.model.DishModel;
import com.food.mall.square.domain.model.RestaurantModel;
import com.food.mall.square.domain.spi.persistence.IDishPersistencePort;

public class DishUseCase implements IDishServicePort {

    private final IDishPersistencePort dishPersistence;
    private final ICategoryServicePort categoryService;
    private final IRestaurantServicePort restaurantService;

    public DishUseCase(IDishPersistencePort dishPersistence,
                       ICategoryServicePort categoryService,
                       IRestaurantServicePort restaurantService) {
        this.dishPersistence = dishPersistence;
        this.categoryService = categoryService;
        this.restaurantService = restaurantService;
    }

    @Override
    public DishModel createDish(DishModel dishModel) {
        CategoryModel categoryModel = categoryService.getCategoryByName(dishModel.getCategory().getName());
        RestaurantModel restaurantModel = restaurantService.getRestaurantByNit(dishModel.getRestaurant().getNit());
        dishModel.setCategory(categoryModel);
        dishModel.setRestaurant(restaurantModel);
        dishModel.setActive(true);
        return dishPersistence.createDish(dishModel);
    }

    @Override
    public DishModel updateDish(Long id, DishModel dishChanges) {
        DishModel currentDish = dishPersistence.getDishById(id);
        applyChanges(currentDish, dishChanges);
        return dishPersistence.updateDish(currentDish);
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
}
