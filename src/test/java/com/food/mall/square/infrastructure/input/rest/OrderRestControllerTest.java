package com.food.mall.square.infrastructure.input.rest;

import com.food.mall.square.application.dto.builder.request.OrderRequestDtoTestBuilder;
import com.food.mall.square.application.dto.builder.response.OrderResponseDtoTestBuilder;
import com.food.mall.square.application.dto.request.OrderDishRequestDto;
import com.food.mall.square.application.dto.request.OrderRequestDto;
import com.food.mall.square.application.dto.response.OrderResponseDto;
import com.food.mall.square.application.handler.IOrderHandler;
import com.food.mall.square.domain.exception.DishNotFoundInRestaurantException;
import com.food.mall.square.domain.exception.OrderInProgressException;
import com.food.mall.square.domain.model.Role;
import com.food.mall.square.infrastructure.configuration.security.SecurityConfig;
import com.food.mall.square.infrastructure.exceptionhandler.SecurityErrorHandler;
import com.food.mall.square.infrastructure.out.jpa.exception.RestaurantNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Arrays;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderRestController.class)
@Import({SecurityConfig.class, SecurityErrorHandler.class})
@WithMockUser(roles = OrderRestControllerTest.CLIENT)
class OrderRestControllerTest {

    // package-private so it can be used in annotations
    static final String CLIENT = "CLIENT";

    private static final String ORDERS_URL = "/api/v1/orders";

    private static final String VALIDATION_ERROR_MESSAGE = "La solicitud tiene datos inválidos";
    private static final String MALFORMED_REQUEST_MESSAGE = "El cuerpo de la solicitud no es válido o tiene un formato incorrecto";
    private static final String INTERNAL_ERROR_MESSAGE = "Ocurrió un error inesperado";
    private static final String UNAUTHORIZED_MESSAGE = "Debes iniciar sesión para acceder a este recurso";
    private static final String FORBIDDEN_MESSAGE = "No tienes permisos para realizar esta acción";

    private static final String RESTAURANT_REQUIRED_MESSAGE = "El restaurante es obligatorio";
    private static final String RESTAURANT_ID_POSITIVE_MESSAGE = "El id del restaurante debe ser mayor a 0";
    private static final String DISHES_NOT_EMPTY_MESSAGE = "El pedido debe tener al menos un plato";
    private static final String DISH_NOT_NULL_MESSAGE = "El plato no puede ser nulo";
    private static final String DISH_ID_REQUIRED_MESSAGE = "El id del plato es obligatorio";
    private static final String DISH_ID_POSITIVE_MESSAGE = "El id del plato debe ser mayor a 0";
    private static final String QUANTITY_REQUIRED_MESSAGE = "La cantidad es obligatoria";
    private static final String QUANTITY_POSITIVE_MESSAGE = "La cantidad debe ser mayor a 0";

    private static final String RESTAURANT_NOT_FOUND_MESSAGE = "Resturante no existe";
    private static final String DISH_NOT_FOUND_IN_RESTAURANT_MESSAGE =
            "Uno o más platos no existen o no pertenecen a este restaurante";
    private static final String ORDER_IN_PROGRESS_MESSAGE = "Ya tienes un pedido en proceso";

    // Token values: the JwtDecoder is mocked, so the text itself is never verified
    private static final String INVALID_TOKEN = "invalid.jwt.token";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String TEST_USER = "user";

    private static final String VALID_JSON = OrderRequestDtoTestBuilder.anOrderRequest().toJson();
    private static final OrderResponseDto DEFAULT_RESPONSE = OrderResponseDtoTestBuilder.anOrderResponse().build();

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private IOrderHandler orderHandler;
    @MockitoBean
    private JwtDecoder jwtDecoder;

    // ---------- Security ----------

    @Test
    @WithAnonymousUser
    void createOrderShouldReturnUnauthorizedWithoutToken() throws Exception {
        performCreateOrder(VALID_JSON)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value(UNAUTHORIZED_MESSAGE));

        verify(orderHandler, never()).createOrder(any());
    }

    @Test
    @WithAnonymousUser
    void createOrderShouldReturnUnauthorizedWhenTokenIsInvalid() throws Exception {
        when(jwtDecoder.decode(INVALID_TOKEN)).thenThrow(new BadJwtException("invalid signature"));

        mockMvc.perform(createOrderRequest(VALID_JSON)
                        .header(HttpHeaders.AUTHORIZATION, BEARER_PREFIX + INVALID_TOKEN))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(UNAUTHORIZED_MESSAGE));

        verify(orderHandler, never()).createOrder(any());
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = CLIENT, mode = EnumSource.Mode.EXCLUDE)
    void createOrderShouldReturnForbiddenWhenUserIsNotClient(Role role) throws Exception {
        mockMvc.perform(createOrderRequest(VALID_JSON)
                        .with(user(TEST_USER).roles(role.name())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value(FORBIDDEN_MESSAGE));

        verify(orderHandler, never()).createOrder(any());
    }

    // ---------- Create order ----------

    @Test
    void createOrderShouldReturnCreated() throws Exception {
        when(orderHandler.createOrder(any(OrderRequestDto.class))).thenReturn(DEFAULT_RESPONSE);

        performCreateOrder(VALID_JSON)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(DEFAULT_RESPONSE.id()))
                .andExpect(jsonPath("$.restaurantId").value(DEFAULT_RESPONSE.restaurantId()))
                .andExpect(jsonPath("$.status").value(DEFAULT_RESPONSE.status()))
                // ISO-8601 without time zone, e.g. 2026-12-09T13:00:15
                .andExpect(jsonPath("$.dateTime").value(DEFAULT_RESPONSE.dateTime().toString()))
                .andExpect(jsonPath("$.dishes.length()").value(1))
                .andExpect(jsonPath("$.dishes[0].dishId").value(DEFAULT_RESPONSE.dishes().getFirst().dishId()))
                .andExpect(jsonPath("$.dishes[0].quantity").value(DEFAULT_RESPONSE.dishes().getFirst().quantity()))
                // the client comes from the token, it is never part of the response
                .andExpect(jsonPath("$.clientId").doesNotExist());

        // the JSON body reaches the handler as the same DTO
        verify(orderHandler).createOrder(OrderRequestDtoTestBuilder.anOrderRequest().build());
    }

    @Test
    void createOrderShouldOmitNullFieldsInResponse() throws Exception {
        OrderResponseDto response = OrderResponseDtoTestBuilder.anOrderResponse().withDateTime(null).build();
        when(orderHandler.createOrder(any(OrderRequestDto.class))).thenReturn(response);

        performCreateOrder(VALID_JSON)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.dateTime").doesNotExist());
    }

    // ---------- Validation ----------

    @Test
    void createOrderShouldReturnBadRequestWhenRestaurantIdIsMissing() throws Exception {
        String body = OrderRequestDtoTestBuilder.anOrderRequest().withRestaurantId(null).toJson();

        performCreateOrder(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(VALIDATION_ERROR_MESSAGE))
                .andExpect(jsonPath("$.errors.restaurantId").value(RESTAURANT_REQUIRED_MESSAGE));

        verify(orderHandler, never()).createOrder(any());
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    void createOrderShouldReturnBadRequestWhenRestaurantIdIsNotPositive(long restaurantId) throws Exception {
        String body = OrderRequestDtoTestBuilder.anOrderRequest().withRestaurantId(restaurantId).toJson();

        performCreateOrder(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.restaurantId").value(RESTAURANT_ID_POSITIVE_MESSAGE));

        verify(orderHandler, never()).createOrder(any());
    }

    @Test
    void createOrderShouldReturnBadRequestWhenDishesAreEmpty() throws Exception {
        String body = OrderRequestDtoTestBuilder.anOrderRequest().withDishes(List.of()).toJson();

        performCreateOrder(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.dishes").value(DISHES_NOT_EMPTY_MESSAGE));

        verify(orderHandler, never()).createOrder(any());
    }

    @Test
    void createOrderShouldReturnBadRequestWhenDishesAreMissing() throws Exception {
        String body = OrderRequestDtoTestBuilder.anOrderRequest().withDishes(null).toJson();

        performCreateOrder(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.dishes").value(DISHES_NOT_EMPTY_MESSAGE));

        verify(orderHandler, never()).createOrder(any());
    }

    @Test
    void createOrderShouldReturnBadRequestWhenADishIsNull() throws Exception {
        // Arrays.asList allows null elements, List.of does not
        String body = OrderRequestDtoTestBuilder.anOrderRequest()
                .withDishes(Arrays.asList((OrderDishRequestDto) null))
                .toJson();

        performCreateOrder(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['dishes[0]']").value(DISH_NOT_NULL_MESSAGE));

        verify(orderHandler, never()).createOrder(any());
    }

    @Test
    void createOrderShouldReturnBadRequestWithTheIndexOfEachInvalidDish() throws Exception {
        String body = OrderRequestDtoTestBuilder.anOrderRequest()
                .withDishes(List.of(
                        new OrderDishRequestDto(1L, 0),
                        new OrderDishRequestDto(null, 1)))
                .toJson();

        // the advisor keys each error by its path inside the list
        performCreateOrder(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['dishes[0].quantity']").value(QUANTITY_POSITIVE_MESSAGE))
                .andExpect(jsonPath("$.errors['dishes[1].dishId']").value(DISH_ID_REQUIRED_MESSAGE));

        verify(orderHandler, never()).createOrder(any());
    }

    @Test
    void createOrderShouldReturnBadRequestWhenDishFieldsAreMissing() throws Exception {
        String body = OrderRequestDtoTestBuilder.anOrderRequest()
                .withDishes(List.of(new OrderDishRequestDto(null, null)))
                .toJson();

        performCreateOrder(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['dishes[0].dishId']").value(DISH_ID_REQUIRED_MESSAGE))
                .andExpect(jsonPath("$.errors['dishes[0].quantity']").value(QUANTITY_REQUIRED_MESSAGE));

        verify(orderHandler, never()).createOrder(any());
    }

    @Test
    void createOrderShouldReturnBadRequestWhenDishIdIsNotPositive() throws Exception {
        String body = OrderRequestDtoTestBuilder.anOrderRequest()
                .withDishes(List.of(new OrderDishRequestDto(-1L, 1)))
                .toJson();

        performCreateOrder(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['dishes[0].dishId']").value(DISH_ID_POSITIVE_MESSAGE));

        verify(orderHandler, never()).createOrder(any());
    }

    @Test
    void createOrderShouldReturnBadRequestWhenRestaurantIdIsNotNumeric() throws Exception {
        String body = VALID_JSON.replace("\"restaurantId\": 1", "\"restaurantId\": \"abc\"");

        performCreateOrder(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(MALFORMED_REQUEST_MESSAGE));

        verify(orderHandler, never()).createOrder(any());
    }

    @Test
    void createOrderShouldReturnBadRequestWhenQuantityHasDecimals() throws Exception {
        String body = VALID_JSON.replace("\"quantity\": 2", "\"quantity\": 2.5");

        performCreateOrder(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(MALFORMED_REQUEST_MESSAGE));

        verify(orderHandler, never()).createOrder(any());
    }

    // ---------- Business errors ----------

    @Test
    void createOrderShouldReturnNotFoundWhenRestaurantDoesNotExist() throws Exception {
        when(orderHandler.createOrder(any(OrderRequestDto.class)))
                .thenThrow(new RestaurantNotFoundException(RESTAURANT_NOT_FOUND_MESSAGE));

        performCreateOrder(VALID_JSON)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(RESTAURANT_NOT_FOUND_MESSAGE));
    }

    @Test
    void createOrderShouldReturnNotFoundWhenADishIsNotAvailableInTheRestaurant() throws Exception {
        when(orderHandler.createOrder(any(OrderRequestDto.class)))
                .thenThrow(new DishNotFoundInRestaurantException(DISH_NOT_FOUND_IN_RESTAURANT_MESSAGE));

        performCreateOrder(VALID_JSON)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(DISH_NOT_FOUND_IN_RESTAURANT_MESSAGE));
    }

    @Test
    void createOrderShouldReturnConflictWhenClientHasAnOrderInProgress() throws Exception {
        when(orderHandler.createOrder(any(OrderRequestDto.class)))
                .thenThrow(new OrderInProgressException(ORDER_IN_PROGRESS_MESSAGE));

        performCreateOrder(VALID_JSON)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(ORDER_IN_PROGRESS_MESSAGE));
    }

    @Test
    void createOrderShouldReturnInternalServerErrorOnUnexpectedException() throws Exception {
        when(orderHandler.createOrder(any(OrderRequestDto.class)))
                .thenThrow(new IllegalStateException("unexpected"));

        performCreateOrder(VALID_JSON)
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value(INTERNAL_ERROR_MESSAGE));
    }

    // ---------- Helpers ----------

    private ResultActions performCreateOrder(String body) throws Exception {
        return mockMvc.perform(createOrderRequest(body));
    }

    private static MockHttpServletRequestBuilder createOrderRequest(String body) {
        return post(ORDERS_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }
}