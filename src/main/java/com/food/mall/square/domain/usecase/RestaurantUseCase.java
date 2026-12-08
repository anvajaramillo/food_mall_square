package com.food.mall.square.domain.usecase;

import com.food.mall.square.domain.api.IRestaurantServicePort;
import com.food.mall.square.domain.exception.InvalidRoleException;
import com.food.mall.square.domain.exception.InvalidUserException;
import com.food.mall.square.domain.model.RestaurantModel;
import com.food.mall.square.domain.model.Role;
import com.food.mall.square.domain.model.UserModel;
import com.food.mall.square.domain.security.SecurityRoleService;
import com.food.mall.square.domain.spi.persistence.IRestaurantPersistencePort;
import com.food.mall.square.domain.spi.webclient.IUserWebClientPort;

import java.util.List;
import java.util.Optional;

public class RestaurantUseCase implements IRestaurantServicePort {

    private static final String INVALID_ROLE_EXCEPTION = "rol invalido para asignar un restaurante, debe ser propietario";
    private static final String INVALID_USER_EXCEPTION = "el propietario id no es valido o no existe";

    private final IUserWebClientPort userClient;
    private final IRestaurantPersistencePort restaurantPersistence;
    private final SecurityRoleService securityRoleService;

    public RestaurantUseCase(IUserWebClientPort userClient, IRestaurantPersistencePort restaurantPersistence, SecurityRoleService securityRoleService) {
        this.userClient = userClient;
        this.restaurantPersistence = restaurantPersistence;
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

    // Sorting is a query detail and is resolved in the persistence adapter
    @Override
    public List<RestaurantModel> getRestaurants(int page, int size) {
        return restaurantPersistence.getRestaurants(page, size);
    }

    @Override
    public RestaurantModel getRestaurantById(Long id) {
        return restaurantPersistence.getRestaurantById(id);
    }

}
