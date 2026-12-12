package com.food.mall.square.infrastructure.configuration;

import com.food.mall.square.domain.api.ICategoryServicePort;
import com.food.mall.square.domain.api.IDishServicePort;
import com.food.mall.square.domain.api.IOrderServicePort;
import com.food.mall.square.domain.api.IRestaurantServicePort;
import com.food.mall.square.domain.commonutil.DateUtil;
import com.food.mall.square.domain.commonutil.NotificationGenerator;
import com.food.mall.square.domain.commonutil.TraceGenerator;
import com.food.mall.square.domain.security.SecurityRoleService;
import com.food.mall.square.domain.spi.persistence.ICategoryPersistencePort;
import com.food.mall.square.domain.spi.persistence.IDishPersistencePort;
import com.food.mall.square.domain.spi.persistence.IOrderPersistencePort;
import com.food.mall.square.domain.spi.persistence.IRestaurantEmployeePersistencePort;
import com.food.mall.square.domain.spi.persistence.IRestaurantPersistencePort;
import com.food.mall.square.domain.spi.security.IAuthenticatedUserPort;
import com.food.mall.square.domain.spi.webclient.INotificationWebClientPort;
import com.food.mall.square.domain.spi.webclient.ITraceWebClientPort;
import com.food.mall.square.domain.spi.webclient.IUserWebClientPort;
import com.food.mall.square.domain.usecase.CategoryUseCase;
import com.food.mall.square.domain.usecase.DishUseCase;
import com.food.mall.square.domain.usecase.OrderUseCase;
import com.food.mall.square.domain.usecase.RestaurantUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class ApiConfig {

    private static final ZoneId ZONE_ID = ZoneId.of("America/Bogota");

    @Bean
    public IRestaurantServicePort restaurantUseCase(IUserWebClientPort userClient,
                                                    IRestaurantPersistencePort restaurantPersistence,
                                                    IRestaurantEmployeePersistencePort restaurantEmployeePersistence,
                                                    SecurityRoleService securityRoleService) {
        return new RestaurantUseCase(userClient, restaurantPersistence, restaurantEmployeePersistence, securityRoleService);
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
                                          NotificationGenerator notificationGenerator,
                                          TraceGenerator traceGenerator,
                                          DateUtil dateUtil) {
        return new OrderUseCase(orderPersistence, dishService, restaurantService, authenticatedUser,
                notificationGenerator, traceGenerator, dateUtil);
    }

    @Bean
    public TraceGenerator traceGenerator(IRestaurantServicePort restaurantService,
                                         ITraceWebClientPort traceClient,
                                         DateUtil dateUtil) {
        return new TraceGenerator(restaurantService, traceClient, dateUtil);
    }

    @Bean
    public Clock clock() {
        return Clock.system(ZONE_ID);
    }

    @Bean
    public DateUtil dateUtil(Clock clock) {
        return new DateUtil(clock);
    }

    @Bean
    public NotificationGenerator notificationGenerator(IUserWebClientPort userClient,
                                              INotificationWebClientPort notificationClient) {
        return new NotificationGenerator(userClient, notificationClient, new SecureRandom());
    }

}
