package com.food.mall.square.infrastructure.configuration;

import com.food.mall.square.domain.api.IRestaurantServicePort;
import com.food.mall.square.domain.security.SecurityRoleService;
import com.food.mall.square.domain.spi.persistence.IRestaurantPersistencePort;
import com.food.mall.square.domain.spi.webclient.IUserWebClientPort;
import com.food.mall.square.domain.usecase.RestaurantUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ApiConfig {

    @Bean
    public IRestaurantServicePort restaurantUseCase(IUserWebClientPort userClient,
                                                    IRestaurantPersistencePort restaurantPersistence,
                                                    SecurityRoleService securityRoleService) {
        return new RestaurantUseCase(userClient, restaurantPersistence, securityRoleService);
    }

    @Bean
    public SecurityRoleService securityRoleService() {
        return new SecurityRoleService();
    }

}
