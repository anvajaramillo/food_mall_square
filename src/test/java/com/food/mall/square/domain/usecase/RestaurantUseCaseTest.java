package com.food.mall.square.domain.usecase;

import com.food.mall.square.domain.exception.InvalidRoleException;
import com.food.mall.square.domain.exception.InvalidUserException;
import com.food.mall.square.domain.model.RestaurantModel;
import com.food.mall.square.domain.model.Role;
import com.food.mall.square.domain.model.UserModel;
import com.food.mall.square.domain.model.builder.RestaurantModelTestBuilder;
import com.food.mall.square.domain.model.builder.UserModelTestBuilder;
import com.food.mall.square.domain.security.SecurityRoleService;
import com.food.mall.square.domain.spi.persistence.IRestaurantPersistencePort;
import com.food.mall.square.domain.spi.webclient.IUserWebClientPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RestaurantUseCaseTest {

    private static final Long OWNER_ID = 2L;
    private static final Long GENERATED_ID = 1L;
    private static final String INVALID_USER_MESSAGE = "el propietario id no es valido o no existe";
    private static final String INVALID_ROLE_MESSAGE = "rol invalido para asignar un restaurante, debe ser propietario";
    private static final String RESTAURANT_NIT = "900123456";

    @Mock
    private IUserWebClientPort userClient;
    @Mock
    private IRestaurantPersistencePort restaurantPersistence;
    @Spy
    private SecurityRoleService securityRoleService;
    @InjectMocks
    private RestaurantUseCase restaurantUseCase;

    private final RestaurantModel restaurantToCreate = RestaurantModelTestBuilder.aNewRestaurant()
            .withOwnerId(OWNER_ID)
            .build();
    private final RestaurantModel createdRestaurant = RestaurantModelTestBuilder.aRestaurant()
            .withId(GENERATED_ID)
            .withOwnerId(OWNER_ID)
            .build();

    @Test
    void createRestaurantShouldPersistWhenOwnerIsValid() {
        UserModel owner = UserModelTestBuilder.anOwner().withId(OWNER_ID).build();
        when(userClient.getUserById(OWNER_ID)).thenReturn(Optional.of(owner));
        when(restaurantPersistence.createRestaurant(restaurantToCreate)).thenReturn(createdRestaurant);

        RestaurantModel result = restaurantUseCase.createRestaurant(restaurantToCreate);

        assertSame(createdRestaurant, result);
        assertEquals(GENERATED_ID, result.getId());

        // Owner must be validated before persisting
        InOrder order = inOrder(userClient, securityRoleService, restaurantPersistence);
        order.verify(userClient).getUserById(OWNER_ID);
        order.verify(securityRoleService).isOwner(Role.OWNER);
        order.verify(restaurantPersistence).createRestaurant(restaurantToCreate);
    }

    @Test
    void createRestaurantShouldThrowInvalidUserExceptionWhenOwnerDoesNotExist() {
        when(userClient.getUserById(OWNER_ID)).thenReturn(Optional.empty());

        InvalidUserException exception = assertThrows(InvalidUserException.class,
                () -> restaurantUseCase.createRestaurant(restaurantToCreate));

        assertEquals(INVALID_USER_MESSAGE, exception.getMessage());
        verifyNoInteractions(securityRoleService, restaurantPersistence);
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, mode = EnumSource.Mode.EXCLUDE, names = "OWNER")
    void createRestaurantShouldThrowInvalidRoleExceptionWhenUserIsNotOwner(Role role) {
        UserModel notOwner = UserModelTestBuilder.aUser().withId(OWNER_ID).withRole(role).build();
        when(userClient.getUserById(OWNER_ID)).thenReturn(Optional.of(notOwner));

        InvalidRoleException exception = assertThrows(InvalidRoleException.class,
                () -> restaurantUseCase.createRestaurant(restaurantToCreate));

        assertEquals(INVALID_ROLE_MESSAGE, exception.getMessage());
        verify(securityRoleService).isOwner(role);
        verify(restaurantPersistence, never()).createRestaurant(any());
    }

    @Test
    void createRestaurantShouldPropagateExceptionWhenUsersServiceFails() {
        RuntimeException usersServiceError = new RuntimeException("users service down");
        when(userClient.getUserById(OWNER_ID)).thenThrow(usersServiceError);

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> restaurantUseCase.createRestaurant(restaurantToCreate));

        assertSame(usersServiceError, thrown);
        verifyNoInteractions(restaurantPersistence);
    }

    @Test
    void getRestaurantByNitShouldDelegateToPersistence() {
        RestaurantModel restaurant = RestaurantModelTestBuilder.aRestaurant().build();
        when(restaurantPersistence.getRestaurantByNit(RESTAURANT_NIT)).thenReturn(restaurant);

        RestaurantModel result = restaurantUseCase.getRestaurantByNit(RESTAURANT_NIT);

        assertSame(restaurant, result);
        verify(restaurantPersistence).getRestaurantByNit(RESTAURANT_NIT);
        verifyNoInteractions(userClient);
    }

    @Test
    void getRestaurantByNitShouldPropagateExceptionWhenRestaurantDoesNotExist() {
        RuntimeException notFound = new RuntimeException("restaurant not found");
        when(restaurantPersistence.getRestaurantByNit(RESTAURANT_NIT)).thenThrow(notFound);

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> restaurantUseCase.getRestaurantByNit(RESTAURANT_NIT));

        assertSame(notFound, thrown);
        verifyNoInteractions(userClient);
    }
}