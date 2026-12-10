package com.food.mall.square.domain.usecase;

import com.food.mall.square.domain.exception.InvalidRoleException;
import com.food.mall.square.domain.exception.InvalidUserException;
import com.food.mall.square.domain.model.PageModel;
import com.food.mall.square.domain.model.RestaurantModel;
import com.food.mall.square.domain.model.Role;
import com.food.mall.square.domain.model.UserModel;
import com.food.mall.square.domain.model.builder.RestaurantModelTestBuilder;
import com.food.mall.square.domain.model.builder.UserModelTestBuilder;
import com.food.mall.square.domain.security.SecurityRoleService;
import com.food.mall.square.domain.spi.persistence.IRestaurantEmployeePersistencePort;
import com.food.mall.square.domain.spi.persistence.IRestaurantPersistencePort;
import com.food.mall.square.domain.spi.webclient.IUserWebClientPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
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
    private static final int PAGE = 1;
    private static final int PAGE_SIZE = 10;
    private static final Long EMPLOYEE_ID = 4L;
    private static final Long RESTAURANT_ID = 15L;

    @Mock
    private IUserWebClientPort userClient;
    @Mock
    private IRestaurantPersistencePort restaurantPersistence;
    @Mock
    private IRestaurantEmployeePersistencePort restaurantEmployeePersistence;
    @Spy
    private SecurityRoleService securityRoleService;
    @InjectMocks
    private RestaurantUseCase restaurantUseCase;

    @Captor
    private ArgumentCaptor<RestaurantModel> restaurantCaptor;

    // Builder defaults already use id = GENERATED_ID and ownerId = OWNER_ID
    private final RestaurantModel restaurantToCreate = RestaurantModelTestBuilder.aNewRestaurant().build();
    private final RestaurantModel createdRestaurant = RestaurantModelTestBuilder.aRestaurant().build();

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
        order.verify(restaurantPersistence).createRestaurant(restaurantCaptor.capture());

        // The use case sends the restaurant to persistence without altering its values
        RestaurantModel persisted = restaurantCaptor.getValue();
        assertSame(restaurantToCreate, persisted);
        assertThat(persisted).usingRecursiveComparison()
                .isEqualTo(RestaurantModelTestBuilder.aNewRestaurant().build());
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
        when(restaurantPersistence.getRestaurantByNit(RESTAURANT_NIT)).thenReturn(createdRestaurant);

        RestaurantModel result = restaurantUseCase.getRestaurantByNit(RESTAURANT_NIT);

        assertSame(createdRestaurant, result);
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

    @Test
    void getRestaurantsShouldDelegateToPersistence() {
        PageModel<RestaurantModel> restaurantsPage = PageModel.of(List.of(createdRestaurant), PAGE, PAGE_SIZE, false);
        when(restaurantPersistence.getRestaurants(PAGE, PAGE_SIZE)).thenReturn(restaurantsPage);

        PageModel<RestaurantModel> result = restaurantUseCase.getRestaurants(PAGE, PAGE_SIZE);

        assertSame(restaurantsPage, result);
        verifyNoInteractions(userClient, securityRoleService);
    }

    @Test
    void getRestaurantByIdShouldDelegateToPersistence() {
        when(restaurantPersistence.getRestaurantById(GENERATED_ID)).thenReturn(createdRestaurant);

        RestaurantModel result = restaurantUseCase.getRestaurantById(GENERATED_ID);

        assertSame(createdRestaurant, result);
        verifyNoInteractions(userClient);
    }

    // ---------- Restaurant employees ----------

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void isEmployeeOfRestaurantShouldDelegateToPersistence(boolean isBelonged) {
        when(restaurantEmployeePersistence.isEmployeeOfRestaurant(EMPLOYEE_ID, RESTAURANT_ID)).thenReturn(isBelonged);

        assertEquals(isBelonged, restaurantUseCase.isEmployeeOfRestaurant(EMPLOYEE_ID, RESTAURANT_ID));

        verify(restaurantEmployeePersistence).isEmployeeOfRestaurant(EMPLOYEE_ID, RESTAURANT_ID);
        verifyNoInteractions(userClient, restaurantPersistence);
    }
}
