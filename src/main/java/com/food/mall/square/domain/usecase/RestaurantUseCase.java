package com.food.mall.square.domain.usecase;

import com.food.mall.square.domain.api.IRestaurantServicePort;
import com.food.mall.square.domain.exception.InvalidRoleException;
import com.food.mall.square.domain.exception.InvalidUserException;
import com.food.mall.square.domain.model.PageModel;
import com.food.mall.square.domain.model.RestaurantModel;
import com.food.mall.square.domain.model.Role;
import com.food.mall.square.domain.model.UserModel;
import com.food.mall.square.domain.security.SecurityRoleService;
import com.food.mall.square.domain.spi.persistence.IRestaurantEmployeePersistencePort;
import com.food.mall.square.domain.spi.persistence.IRestaurantPersistencePort;
import com.food.mall.square.domain.spi.webclient.IUserWebClientPort;

import java.util.Optional;

public class RestaurantUseCase implements IRestaurantServicePort {

    private static final String INVALID_ROLE_EXCEPTION = "rol invalido para asignar un restaurante, debe ser propietario";
    private static final String INVALID_USER_EXCEPTION = "el propietario id no es valido o no existe";

    private final IUserWebClientPort userClient;
    private final IRestaurantPersistencePort restaurantPersistence;
    private final IRestaurantEmployeePersistencePort restaurantEmployeePersistence;
    private final SecurityRoleService securityRoleService;

    public RestaurantUseCase(IUserWebClientPort userClient,
                             IRestaurantPersistencePort restaurantPersistence,
                             IRestaurantEmployeePersistencePort restaurantEmployeePersistence,
                             SecurityRoleService securityRoleService) {
        this.userClient = userClient;
        this.restaurantPersistence = restaurantPersistence;
        this.restaurantEmployeePersistence = restaurantEmployeePersistence;
        this.securityRoleService = securityRoleService;
    }


    @Override
    public RestaurantModel createRestaurant(RestaurantModel restaurant) {
        validateUser(restaurant.getOwnerId());
        return restaurantPersistence.createRestaurant(restaurant);
    }

    private void validateUser(Long ownerId) {
        Optional<UserModel> userModelOpt = userClient.getUserById(ownerId);
        if (userModelOpt.isEmpty()) {
            throw new InvalidUserException(INVALID_USER_EXCEPTION);
        }
        validateIsOwner(userModelOpt.get().getRole());
    }

    private void validateIsOwner(Role role) {
        if (!securityRoleService.isOwner(role)) {
            throw new InvalidRoleException(INVALID_ROLE_EXCEPTION);
        }
    }

    @Override
    public RestaurantModel getRestaurantByNit(String nit) {
        return restaurantPersistence.getRestaurantByNit(nit);
    }

    @Override
    public PageModel<RestaurantModel> getRestaurants(int page, int size) {
        return restaurantPersistence.getRestaurants(page, size);
    }

    @Override
    public RestaurantModel getRestaurantById(Long id) {
        return restaurantPersistence.getRestaurantById(id);
    }

    @Override
    public boolean isEmployeeOfRestaurant(Long employeeId, Long restaurantId) {
        return restaurantEmployeePersistence.isEmployeeOfRestaurant(employeeId, restaurantId);
    }

}
