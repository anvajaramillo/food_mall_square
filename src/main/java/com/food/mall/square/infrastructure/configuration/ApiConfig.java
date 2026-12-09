package com.food.mall.square.infrastructure.configuration;

import com.food.mall.square.domain.api.ICategoryServicePort;
import com.food.mall.square.domain.api.IDishServicePort;
import com.food.mall.square.domain.api.IOrderServicePort;
import com.food.mall.square.domain.api.IRestaurantServicePort;
import com.food.mall.square.domain.security.SecurityRoleService;
import com.food.mall.square.domain.spi.persistence.ICategoryPersistencePort;
import com.food.mall.square.domain.spi.persistence.IDishPersistencePort;
import com.food.mall.square.domain.spi.persistence.IOrderPersistencePort;
import com.food.mall.square.domain.spi.persistence.IRestaurantPersistencePort;
import com.food.mall.square.domain.spi.security.IAuthenticatedUserPort;
import com.food.mall.square.domain.spi.webclient.IUserWebClientPort;
import com.food.mall.square.domain.usecase.CategoryUseCase;
import com.food.mall.square.domain.usecase.DishUseCase;
import com.food.mall.square.domain.usecase.OrderUseCase;
import com.food.mall.square.domain.usecase.RestaurantUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ApiConfig {

    @Bean
    public IRestaurantServicePort restaurantUseCase(IUserWebClientPort userClient,
                                                    IRestaurantPersistencePort restaurantPersistence,
                                                    SecurityRoleService securityRoleService) {
        return new RestaurantUseCase(userClient, restaurantPersistence, securityRoleService);
    }

    @Bean
    public IDishServicePort dishUseCase(IDishPersistencePort dishPersistence,
                                        ICategoryServicePort categoryService,
                                        IRestaurantServicePort restaurantService,
                                        IAuthenticatedUserPort authenticatedUser) {
        return new DishUseCase(dishPersistence, categoryService, restaurantService, authenticatedUser);
    }


    @Bean
    public ICategoryServicePort categoryUseCase(ICategoryPersistencePort categoryPersistence) {
        return new CategoryUseCase(categoryPersistence);
    }

    @Bean
    public SecurityRoleService securityRoleService() {
        return new SecurityRoleService();
    }

    @Bean
    public IOrderServicePort orderUseCase(IOrderPersistencePort orderPersistence,
                                          IDishServicePort dishService,
                                          IRestaurantServicePort restaurantService,
                                          IAuthenticatedUserPort authenticatedUser,
                                          Clock clock) {
        return new OrderUseCase(orderPersistence, dishService, restaurantService, authenticatedUser, clock);
    }

    // Injected so tests can fix the current date and time
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

}
