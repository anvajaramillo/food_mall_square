package com.food.mall.square.infrastructure.input.rest;

import com.food.mall.square.application.dto.builder.request.OrderDeliveryRequestDtoTestBuilder;
import com.food.mall.square.application.dto.builder.request.OrderRequestDtoTestBuilder;
import com.food.mall.square.application.dto.builder.response.OrderResponseDtoTestBuilder;
import com.food.mall.square.application.dto.request.OrderDeliveryRequestDto;
import com.food.mall.square.application.dto.request.OrderDishRequestDto;
import com.food.mall.square.application.dto.request.OrderRequestDto;
import com.food.mall.square.application.dto.response.OrderResponseDto;
import com.food.mall.square.application.dto.response.PageResponseDto;
import com.food.mall.square.application.handler.IOrderHandler;
import com.food.mall.square.domain.exception.NotOrderOwnerException;
import com.food.mall.square.domain.exception.DishNotFoundInRestaurantException;
import com.food.mall.square.domain.exception.InvalidOrderStatusTransitionException;
import com.food.mall.square.domain.exception.InvalidPinException;
import com.food.mall.square.domain.exception.InvalidUserException;
import com.food.mall.square.domain.exception.NoRestaurantEmployeeException;
import com.food.mall.square.domain.exception.OrderInProgressException;
import com.food.mall.square.domain.model.OrderStatus;
import com.food.mall.square.domain.model.Role;
import com.food.mall.square.infrastructure.configuration.security.SecurityConfig;
import com.food.mall.square.infrastructure.exceptionhandler.SecurityErrorHandler;
import com.food.mall.square.infrastructure.out.jpa.exception.OrderNotFoundException;
import com.food.mall.square.infrastructure.out.jpa.exception.RestaurantNotFoundException;
import com.food.mall.square.infrastructure.out.webclient.exception.NotificationDeliveryException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderRestController.class)
@Import({SecurityConfig.class, SecurityErrorHandler.class})
@WithMockUser(roles = OrderRestControllerTest.CLIENT)
class OrderRestControllerTest {

    // package-private so it can be used in annotations
    static final String CLIENT = "CLIENT";
    static final String EMPLOYEE = "EMPLOYEE";

    private static final String ORDERS_URL = "/api/v1/orders";
    private static final String IN_PREPARATION_URL = ORDERS_URL + "/{orderId}/statuses/in-preparation";
    private static final Long ORDER_ID = 1L;
    private static final String ORDER_ID_PARAM = "orderId";
    private static final String ORDER_ID_POSITIVE_MESSAGE = "El id del pedido debe ser mayor a 0";
    private static final String ORDER_NOT_FOUND_MESSAGE = "El pedido no existe";
    private static final String INVALID_TRANSITION_MESSAGE = "El pedido está en estado %s y no puede pasar a %s"
            .formatted(OrderStatus.DELIVERED.getKey(), OrderStatus.IN_PREPARATION.getKey());
    private static final String RESTAURANT_ORDERS_URL = ORDERS_URL + "/restaurants/{restaurantId}";
    private static final String READY_URL = ORDERS_URL + "/{orderId}/statuses/ready";
    private static final String DELIVERED_URL = ORDERS_URL + "/{orderId}/statuses/delivered";
    private static final String PIN = OrderDeliveryRequestDtoTestBuilder.PIN;
    private static final String VALID_DELIVERY_JSON = OrderDeliveryRequestDtoTestBuilder.aDeliveryRequest().toJson();
    private static final String INVALID_PIN_MESSAGE = "El PIN ingresado no es válido";
    private static final String PIN_REQUIRED_MESSAGE = "El PIN es obligatorio";
    private static final String PIN_FORMAT_MESSAGE = "El PIN debe tener 4 dígitos";
    // with @PathVariable @Min the body is validated by method validation, so the error key is the parameter name
    private static final String DELIVERY_PARAM = "delivery";
    private static final String DELIVERED_TRANSITION_MESSAGE = "El pedido está en estado %s y no puede pasar a %s"
            .formatted(OrderStatus.IN_PREPARATION.getKey(), OrderStatus.DELIVERED.getKey());
    private static final String READY_TRANSITION_MESSAGE = "El pedido está en estado %s y no puede pasar a %s"
            .formatted(OrderStatus.PENDING.getKey(), OrderStatus.READY.getKey());
    private static final String CLIENT_NOT_FOUND_MESSAGE = "El cliente del pedido no existe";
    private static final String NOTIFICATION_NOT_SENT_MESSAGE = "No se pudo enviar el mensaje al cliente";
    private static final String CANCELLED_URL = ORDERS_URL + "/{orderId}/statuses/cancelled";
    private static final String NOT_ORDER_OWNER_MESSAGE = "No puedes cancelar un pedido que no es tuyo";
    private static final String ORDER_NOT_CANCELLABLE_MESSAGE =
            "Lo sentimos, tu pedido ya está en preparación y no puede cancelarse";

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

    private static final Long RESTAURANT_ID = 15L;
    private static final String STATUS = OrderStatus.PENDING.getKey();
    private static final int PAGE = 1;
    private static final int SIZE = 10;
    private static final String STATUS_PARAM = "status";
    private static final String PAGE_PARAM = "page";
    private static final String SIZE_PARAM = "size";
    private static final String RESTAURANT_ID_PARAM = "restaurantId";
    private static final String UNKNOWN_STATUS = "FOO";
    private static final String UNKNOWN_STATUS_MESSAGE = "Estado de pedido desconocido: " + UNKNOWN_STATUS;
    private static final String NO_RESTAURANT_EMPLOYEE_MESSAGE = "No perteneces a este restaurante";
    private static final String PAGE_MIN_MESSAGE = "La página debe ser mayor o igual a 1";
    private static final String SIZE_MIN_MESSAGE = "El tamaño de página debe ser mayor o igual a 1";
    private static final String SIZE_MAX_MESSAGE = "El tamaño de página no puede ser mayor a 50";
    private static final String MISSING_PARAMETER_MESSAGE = "El parámetro '%s' es obligatorio";
    private static final String INVALID_PARAMETER_FORMAT_MESSAGE = "El parámetro '%s' no tiene un formato válido";
    private static final OrderResponseDto LISTED_ORDER = OrderResponseDtoTestBuilder.anOrderResponse()
            .withRestaurantId(RESTAURANT_ID)
            .build();
    private static final PageResponseDto<OrderResponseDto> ORDERS_PAGE =
            new PageResponseDto<>(List.of(LISTED_ORDER), PAGE, SIZE, 1, true, false);
    private static final PageResponseDto<OrderResponseDto> EMPTY_PAGE =
            new PageResponseDto<>(List.of(), 100, SIZE, 0, false, true);

    // Token values: the JwtDecoder is mocked, so the text itself is never verified
    private static final String INVALID_TOKEN = "invalid.jwt.token";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String TEST_USER = "user";

    private static final String VALID_JSON = OrderRequestDtoTestBuilder.anOrderRequest().toJson();
    private static final OrderResponseDto DEFAULT_RESPONSE = OrderResponseDtoTestBuilder.aCreatedOrderResponse().build();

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
                // the client comes from the token and is returned in the response
                .andExpect(jsonPath("$.clientId").value(DEFAULT_RESPONSE.clientId()))
                // no chef yet: null fields are omitted
                .andExpect(jsonPath("$.chefId").doesNotExist());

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

    // ========== List orders by restaurant and status ==========

    // ---------- Security ----------

    @Test
    @WithAnonymousUser
    void getOrdersShouldReturnUnauthorizedWithoutToken() throws Exception {
        performGetOrders(RESTAURANT_ID, STATUS, PAGE, SIZE)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value(UNAUTHORIZED_MESSAGE));

        verify(orderHandler, never()).getOrdersByRestaurantAndStatus(anyLong(), anyString(), anyInt(), anyInt());
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = EMPLOYEE, mode = EnumSource.Mode.EXCLUDE)
    void getOrdersShouldReturnForbiddenWhenUserIsNotEmployee(Role role) throws Exception {
        mockMvc.perform(getOrdersRequest(RESTAURANT_ID, STATUS, PAGE, SIZE)
                        .with(user(TEST_USER).roles(role.name())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value(FORBIDDEN_MESSAGE));

        verify(orderHandler, never()).getOrdersByRestaurantAndStatus(anyLong(), anyString(), anyInt(), anyInt());
    }

    // ---------- Success ----------

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void getOrdersShouldReturnOrdersWithAllTheirFields() throws Exception {
        when(orderHandler.getOrdersByRestaurantAndStatus(RESTAURANT_ID, STATUS, PAGE, SIZE)).thenReturn(ORDERS_PAGE);

        performGetOrders(RESTAURANT_ID, STATUS, PAGE, SIZE)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(LISTED_ORDER.id()))
                .andExpect(jsonPath("$.content[0].restaurantId").value(LISTED_ORDER.restaurantId()))
                .andExpect(jsonPath("$.content[0].clientId").value(LISTED_ORDER.clientId()))
                .andExpect(jsonPath("$.content[0].status").value(LISTED_ORDER.status()))
                .andExpect(jsonPath("$.content[0].dateTime").value(LISTED_ORDER.dateTime().toString()))
                .andExpect(jsonPath("$.content[0].dishes[0].dishId").value(LISTED_ORDER.dishes().getFirst().dishId()))
                .andExpect(jsonPath("$.content[0].dishes[0].dishName").value(LISTED_ORDER.dishes().getFirst().dishName()))
                .andExpect(jsonPath("$.content[0].dishes[0].quantity").value(LISTED_ORDER.dishes().getFirst().quantity()))
                // nobody has taken the order yet: the chef is omitted
                .andExpect(jsonPath("$.content[0].chefId").doesNotExist())
                .andExpect(jsonPath("$.page").value(ORDERS_PAGE.page()))
                .andExpect(jsonPath("$.size").value(ORDERS_PAGE.size()))
                .andExpect(jsonPath("$.numberOfElements").value(ORDERS_PAGE.numberOfElements()))
                .andExpect(jsonPath("$.first").value(ORDERS_PAGE.first()))
                .andExpect(jsonPath("$.last").value(ORDERS_PAGE.last()));

        verify(orderHandler).getOrdersByRestaurantAndStatus(RESTAURANT_ID, STATUS, PAGE, SIZE);
    }

    @ParameterizedTest
    @EnumSource(OrderStatus.class)
    @WithMockUser(roles = EMPLOYEE)
    void getOrdersShouldPassTheStatusKeyToTheHandler(OrderStatus orderStatus) throws Exception {
        // the controller does not convert the key: the handler does
        when(orderHandler.getOrdersByRestaurantAndStatus(RESTAURANT_ID, orderStatus.getKey(), 2, 5))
                .thenReturn(EMPTY_PAGE);

        performGetOrders(RESTAURANT_ID, orderStatus.getKey(), 2, 5)
                .andExpect(status().isOk());

        verify(orderHandler).getOrdersByRestaurantAndStatus(RESTAURANT_ID, orderStatus.getKey(), 2, 5);
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void getOrdersShouldReturnEmptyContentWhenThereAreNoOrders() throws Exception {
        when(orderHandler.getOrdersByRestaurantAndStatus(RESTAURANT_ID, STATUS, 100, SIZE)).thenReturn(EMPTY_PAGE);

        performGetOrders(RESTAURANT_ID, STATUS, 100, SIZE)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.numberOfElements").value(0))
                .andExpect(jsonPath("$.last").value(true));
    }

    // ---------- Business errors ----------

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void getOrdersShouldReturnForbiddenWhenEmployeeDoesNotWorkInTheRestaurant() throws Exception {
        when(orderHandler.getOrdersByRestaurantAndStatus(RESTAURANT_ID, STATUS, PAGE, SIZE))
                .thenThrow(new NoRestaurantEmployeeException(NO_RESTAURANT_EMPLOYEE_MESSAGE));

        performGetOrders(RESTAURANT_ID, STATUS, PAGE, SIZE)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value(NO_RESTAURANT_EMPLOYEE_MESSAGE));
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void getOrdersShouldReturnBadRequestWhenStatusIsUnknown() throws Exception {
        // OrderStatus.fromKey throws IllegalArgumentException in the handler
        when(orderHandler.getOrdersByRestaurantAndStatus(RESTAURANT_ID, UNKNOWN_STATUS, PAGE, SIZE))
                .thenThrow(new IllegalArgumentException(UNKNOWN_STATUS_MESSAGE));

        performGetOrders(RESTAURANT_ID, UNKNOWN_STATUS, PAGE, SIZE)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(UNKNOWN_STATUS_MESSAGE));
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void getOrdersShouldReturnInternalServerErrorOnUnexpectedException() throws Exception {
        when(orderHandler.getOrdersByRestaurantAndStatus(RESTAURANT_ID, STATUS, PAGE, SIZE))
                .thenThrow(new IllegalStateException("unexpected"));

        performGetOrders(RESTAURANT_ID, STATUS, PAGE, SIZE)
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value(INTERNAL_ERROR_MESSAGE));
    }

    // ---------- Validation ----------

    @ParameterizedTest
    @ValueSource(strings = {STATUS_PARAM, PAGE_PARAM, SIZE_PARAM})
    @WithMockUser(roles = EMPLOYEE)
    void getOrdersShouldReturnBadRequestWhenARequiredParamIsMissing(String missingParam) throws Exception {
        MockHttpServletRequestBuilder request = get(RESTAURANT_ORDERS_URL, RESTAURANT_ID);
        if (!STATUS_PARAM.equals(missingParam)) {
            request.param(STATUS_PARAM, STATUS);
        }
        if (!PAGE_PARAM.equals(missingParam)) {
            request.param(PAGE_PARAM, String.valueOf(PAGE));
        }
        if (!SIZE_PARAM.equals(missingParam)) {
            request.param(SIZE_PARAM, String.valueOf(SIZE));
        }

        mockMvc.perform(request)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(MISSING_PARAMETER_MESSAGE.formatted(missingParam)));

        verify(orderHandler, never()).getOrdersByRestaurantAndStatus(anyLong(), anyString(), anyInt(), anyInt());
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    @WithMockUser(roles = EMPLOYEE)
    void getOrdersShouldReturnBadRequestWhenRestaurantIdIsNotPositive(long restaurantId) throws Exception {
        performGetOrders(restaurantId, STATUS, PAGE, SIZE)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(VALIDATION_ERROR_MESSAGE))
                .andExpect(jsonPath("$.errors.restaurantId").value(RESTAURANT_ID_POSITIVE_MESSAGE));

        verify(orderHandler, never()).getOrdersByRestaurantAndStatus(anyLong(), anyString(), anyInt(), anyInt());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    @WithMockUser(roles = EMPLOYEE)
    void getOrdersShouldReturnBadRequestWhenPageIsLessThanOne(int page) throws Exception {
        performGetOrders(RESTAURANT_ID, STATUS, page, SIZE)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.page").value(PAGE_MIN_MESSAGE));

        verify(orderHandler, never()).getOrdersByRestaurantAndStatus(anyLong(), anyString(), anyInt(), anyInt());
    }

    @ParameterizedTest
    @CsvSource({"0, " + SIZE_MIN_MESSAGE, "51, " + SIZE_MAX_MESSAGE})
    @WithMockUser(roles = EMPLOYEE)
    void getOrdersShouldReturnBadRequestWhenSizeIsOutOfRange(int size, String expectedMessage) throws Exception {
        performGetOrders(RESTAURANT_ID, STATUS, PAGE, size)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.size").value(expectedMessage));

        verify(orderHandler, never()).getOrdersByRestaurantAndStatus(anyLong(), anyString(), anyInt(), anyInt());
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void getOrdersShouldAcceptTheMaximumSize() throws Exception {
        when(orderHandler.getOrdersByRestaurantAndStatus(RESTAURANT_ID, STATUS, PAGE, 50)).thenReturn(EMPTY_PAGE);

        performGetOrders(RESTAURANT_ID, STATUS, PAGE, 50)
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void getOrdersShouldReturnBadRequestWhenRestaurantIdIsNotNumeric() throws Exception {
        mockMvc.perform(get(RESTAURANT_ORDERS_URL, "abc")
                        .param(STATUS_PARAM, STATUS)
                        .param(PAGE_PARAM, String.valueOf(PAGE))
                        .param(SIZE_PARAM, String.valueOf(SIZE)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(INVALID_PARAMETER_FORMAT_MESSAGE.formatted(RESTAURANT_ID_PARAM)));

        verify(orderHandler, never()).getOrdersByRestaurantAndStatus(anyLong(), anyString(), anyInt(), anyInt());
    }

    // ========== Assign chef ==========

    @Test
    @WithAnonymousUser
    void markOrderAsInPreparationShouldReturnUnauthorizedWithoutToken() throws Exception {
        performMarkOrderAsInPreparation(ORDER_ID)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(UNAUTHORIZED_MESSAGE));

        verify(orderHandler, never()).markOrderAsInPreparation(any());
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = EMPLOYEE, mode = EnumSource.Mode.EXCLUDE)
    void markOrderAsInPreparationShouldReturnForbiddenWhenUserIsNotEmployee(Role role) throws Exception {
        mockMvc.perform(patch(IN_PREPARATION_URL, ORDER_ID).with(user(TEST_USER).roles(role.name())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(FORBIDDEN_MESSAGE));

        verify(orderHandler, never()).markOrderAsInPreparation(any());
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsInPrepartionShouldReturnThePageOfOrdersInPreparation() throws Exception {
        OrderResponseDto assigned = OrderResponseDtoTestBuilder.anOrderResponse()
                .withId(ORDER_ID)
                .withChefId(4L)
                .withStatus(OrderStatus.IN_PREPARATION.getKey())
                .build();
        PageResponseDto<OrderResponseDto> page = new PageResponseDto<>(List.of(assigned), 1, 10, 1, true, true);
        when(orderHandler.markOrderAsInPreparation(ORDER_ID)).thenReturn(page);

        performMarkOrderAsInPreparation(ORDER_ID)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(ORDER_ID))
                .andExpect(jsonPath("$.content[0].chefId").value(assigned.chefId()))
                .andExpect(jsonPath("$.content[0].status").value(OrderStatus.IN_PREPARATION.getKey()))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(10));

        verify(orderHandler).markOrderAsInPreparation(ORDER_ID);
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsInPrepartionShouldReturnNotFoundWhenOrderDoesNotExist() throws Exception {
        when(orderHandler.markOrderAsInPreparation(ORDER_ID)).thenThrow(new OrderNotFoundException(ORDER_NOT_FOUND_MESSAGE));

        performMarkOrderAsInPreparation(ORDER_ID)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(ORDER_NOT_FOUND_MESSAGE));
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsInPrepartionShouldReturnForbiddenWhenEmployeeDoesNotWorkInTheRestaurant() throws Exception {
        when(orderHandler.markOrderAsInPreparation(ORDER_ID))
                .thenThrow(new NoRestaurantEmployeeException(NO_RESTAURANT_EMPLOYEE_MESSAGE));

        performMarkOrderAsInPreparation(ORDER_ID)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(NO_RESTAURANT_EMPLOYEE_MESSAGE));
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsInPrepartionShouldReturnConflictWhenOrderIsNotPending() throws Exception {
        when(orderHandler.markOrderAsInPreparation(ORDER_ID))
                .thenThrow(new InvalidOrderStatusTransitionException(INVALID_TRANSITION_MESSAGE));

        performMarkOrderAsInPreparation(ORDER_ID)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(INVALID_TRANSITION_MESSAGE));
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsInPrepartionShouldReturnBadRequestWhenOrderIdIsNotPositive(long orderId) throws Exception {
        performMarkOrderAsInPreparation(orderId)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.orderId").value(ORDER_ID_POSITIVE_MESSAGE));

        verify(orderHandler, never()).markOrderAsInPreparation(any());
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsInPrepartionShouldReturnBadRequestWhenOrderIdIsNotNumeric() throws Exception {
        mockMvc.perform(patch(IN_PREPARATION_URL, "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(INVALID_PARAMETER_FORMAT_MESSAGE.formatted(ORDER_ID_PARAM)));

        verify(orderHandler, never()).markOrderAsInPreparation(any());
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsInPreparationShouldReturnInternalServerErrorOnUnexpectedException() throws Exception {
        when(orderHandler.markOrderAsInPreparation(ORDER_ID)).thenThrow(new IllegalStateException("unexpected"));

        performMarkOrderAsInPreparation(ORDER_ID)
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value(INTERNAL_ERROR_MESSAGE));
    }

    // ========== Mark as ready ==========

    @Test
    @WithAnonymousUser
    void markOrderAsReadyShouldReturnUnauthorizedWithoutToken() throws Exception {
        performMarkOrderAsReady(ORDER_ID)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(UNAUTHORIZED_MESSAGE));

        verify(orderHandler, never()).markOrderAsReady(any());
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = EMPLOYEE, mode = EnumSource.Mode.EXCLUDE)
    void markOrderAsReadyShouldReturnForbiddenWhenUserIsNotEmployee(Role role) throws Exception {
        mockMvc.perform(patch(READY_URL, ORDER_ID).with(user(TEST_USER).roles(role.name())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(FORBIDDEN_MESSAGE));

        verify(orderHandler, never()).markOrderAsReady(any());
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsReadyShouldReturnNoContentAndCallTheHandler() throws Exception {
        performMarkOrderAsReady(ORDER_ID)
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(orderHandler).markOrderAsReady(ORDER_ID);
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsReadyShouldReturnNotFoundWhenOrderDoesNotExist() throws Exception {
        doThrow(new OrderNotFoundException(ORDER_NOT_FOUND_MESSAGE)).when(orderHandler).markOrderAsReady(ORDER_ID);

        performMarkOrderAsReady(ORDER_ID)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(ORDER_NOT_FOUND_MESSAGE));
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsReadyShouldReturnNotFoundWhenClientDoesNotExist() throws Exception {
        doThrow(new InvalidUserException(CLIENT_NOT_FOUND_MESSAGE)).when(orderHandler).markOrderAsReady(ORDER_ID);

        performMarkOrderAsReady(ORDER_ID)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(CLIENT_NOT_FOUND_MESSAGE));
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsReadyShouldReturnForbiddenWhenEmployeeDoesNotWorkInTheRestaurant() throws Exception {
        doThrow(new NoRestaurantEmployeeException(NO_RESTAURANT_EMPLOYEE_MESSAGE))
                .when(orderHandler).markOrderAsReady(ORDER_ID);

        performMarkOrderAsReady(ORDER_ID)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(NO_RESTAURANT_EMPLOYEE_MESSAGE));
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsReadyShouldReturnConflictWhenOrderIsNotInPreparation() throws Exception {
        doThrow(new InvalidOrderStatusTransitionException(READY_TRANSITION_MESSAGE))
                .when(orderHandler).markOrderAsReady(ORDER_ID);

        performMarkOrderAsReady(ORDER_ID)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(READY_TRANSITION_MESSAGE));
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsReadyShouldReturnServiceUnavailableWhenTheSmsCannotBeSent() throws Exception {
        doThrow(new NotificationDeliveryException(NOTIFICATION_NOT_SENT_MESSAGE, new IllegalStateException("sns down")))
                .when(orderHandler).markOrderAsReady(ORDER_ID);

        performMarkOrderAsReady(ORDER_ID)
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message").value(NOTIFICATION_NOT_SENT_MESSAGE));
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsReadyShouldReturnBadRequestWhenOrderIdIsNotPositive(long orderId) throws Exception {
        performMarkOrderAsReady(orderId)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.orderId").value(ORDER_ID_POSITIVE_MESSAGE));

        verify(orderHandler, never()).markOrderAsReady(any());
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsReadyShouldReturnBadRequestWhenOrderIdIsNotNumeric() throws Exception {
        mockMvc.perform(patch(READY_URL, "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(INVALID_PARAMETER_FORMAT_MESSAGE.formatted(ORDER_ID_PARAM)));

        verify(orderHandler, never()).markOrderAsReady(any());
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsReadyShouldReturnInternalServerErrorOnUnexpectedException() throws Exception {
        doThrow(new IllegalStateException("unexpected")).when(orderHandler).markOrderAsReady(ORDER_ID);

        performMarkOrderAsReady(ORDER_ID)
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value(INTERNAL_ERROR_MESSAGE));
    }

    // ========== Mark as delivered ==========

    @Test
    @WithAnonymousUser
    void markOrderAsDeliveredShouldReturnUnauthorizedWithoutToken() throws Exception {
        performMarkOrderAsDelivered(ORDER_ID, VALID_DELIVERY_JSON)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(UNAUTHORIZED_MESSAGE));

        verify(orderHandler, never()).markOrderAsDelivered(any(), any());
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = EMPLOYEE, mode = EnumSource.Mode.EXCLUDE)
    void markOrderAsDeliveredShouldReturnForbiddenWhenUserIsNotEmployee(Role role) throws Exception {
        mockMvc.perform(deliveredRequest(ORDER_ID, VALID_DELIVERY_JSON).with(user(TEST_USER).roles(role.name())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(FORBIDDEN_MESSAGE));

        verify(orderHandler, never()).markOrderAsDelivered(any(), any());
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsDeliveredShouldReturnNoContentAndSendThePinToTheHandler() throws Exception {
        performMarkOrderAsDelivered(ORDER_ID, VALID_DELIVERY_JSON)
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        // @WebMvcTest does not run MockitoExtension, so the captor is created here instead of with @Captor
        ArgumentCaptor<OrderDeliveryRequestDto> deliveryCaptor = ArgumentCaptor.forClass(OrderDeliveryRequestDto.class);
        verify(orderHandler).markOrderAsDelivered(eq(ORDER_ID), deliveryCaptor.capture());
        assertEquals(PIN, deliveryCaptor.getValue().pin());
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsDeliveredShouldReturnBadRequestWhenPinDoesNotMatch() throws Exception {
        doThrow(new InvalidPinException(INVALID_PIN_MESSAGE)).when(orderHandler).markOrderAsDelivered(eq(ORDER_ID), any());

        performMarkOrderAsDelivered(ORDER_ID, VALID_DELIVERY_JSON)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(INVALID_PIN_MESSAGE));
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsDeliveredShouldReturnNotFoundWhenOrderDoesNotExist() throws Exception {
        doThrow(new OrderNotFoundException(ORDER_NOT_FOUND_MESSAGE)).when(orderHandler).markOrderAsDelivered(eq(ORDER_ID), any());

        performMarkOrderAsDelivered(ORDER_ID, VALID_DELIVERY_JSON)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(ORDER_NOT_FOUND_MESSAGE));
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsDeliveredShouldReturnForbiddenWhenEmployeeDoesNotWorkInTheRestaurant() throws Exception {
        doThrow(new NoRestaurantEmployeeException(NO_RESTAURANT_EMPLOYEE_MESSAGE))
                .when(orderHandler).markOrderAsDelivered(eq(ORDER_ID), any());

        performMarkOrderAsDelivered(ORDER_ID, VALID_DELIVERY_JSON)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(NO_RESTAURANT_EMPLOYEE_MESSAGE));
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsDeliveredShouldReturnConflictWhenOrderIsNotReady() throws Exception {
        doThrow(new InvalidOrderStatusTransitionException(DELIVERED_TRANSITION_MESSAGE))
                .when(orderHandler).markOrderAsDelivered(eq(ORDER_ID), any());

        performMarkOrderAsDelivered(ORDER_ID, VALID_DELIVERY_JSON)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(DELIVERED_TRANSITION_MESSAGE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"123", "12345", "abcd", "12a4", " 0427"})
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsDeliveredShouldReturnBadRequestWhenPinIsNotFourDigits(String pin) throws Exception {
        performMarkOrderAsDelivered(ORDER_ID, OrderDeliveryRequestDtoTestBuilder.aDeliveryRequest().withPin(pin).toJson())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(VALIDATION_ERROR_MESSAGE))
                .andExpect(jsonPath("$.errors." + DELIVERY_PARAM).value(PIN_FORMAT_MESSAGE));

        verify(orderHandler, never()).markOrderAsDelivered(any(), any());
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsDeliveredShouldReturnBadRequestWhenPinIsMissing() throws Exception {
        performMarkOrderAsDelivered(ORDER_ID, OrderDeliveryRequestDtoTestBuilder.aDeliveryRequest().withPin(null).toJson())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(VALIDATION_ERROR_MESSAGE))
                .andExpect(jsonPath("$.errors." + DELIVERY_PARAM).value(PIN_REQUIRED_MESSAGE));

        verify(orderHandler, never()).markOrderAsDelivered(any(), any());
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsDeliveredShouldReturnBadRequestWhenBodyIsMissing() throws Exception {
        mockMvc.perform(patch(DELIVERED_URL, ORDER_ID).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(MALFORMED_REQUEST_MESSAGE));

        verify(orderHandler, never()).markOrderAsDelivered(any(), any());
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsDeliveredShouldReturnBadRequestWhenOrderIdIsNotPositive(long orderId) throws Exception {
        performMarkOrderAsDelivered(orderId, VALID_DELIVERY_JSON)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.orderId").value(ORDER_ID_POSITIVE_MESSAGE));

        verify(orderHandler, never()).markOrderAsDelivered(any(), any());
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsDeliveredShouldReturnBadRequestWhenOrderIdIsNotNumeric() throws Exception {
        mockMvc.perform(patch(DELIVERED_URL, "abc")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_DELIVERY_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(INVALID_PARAMETER_FORMAT_MESSAGE.formatted(ORDER_ID_PARAM)));

        verify(orderHandler, never()).markOrderAsDelivered(any(), any());
    }

    @Test
    @WithMockUser(roles = EMPLOYEE)
    void markOrderAsDeliveredShouldReturnInternalServerErrorOnUnexpectedException() throws Exception {
        doThrow(new IllegalStateException("unexpected")).when(orderHandler).markOrderAsDelivered(eq(ORDER_ID), any());

        performMarkOrderAsDelivered(ORDER_ID, VALID_DELIVERY_JSON)
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value(INTERNAL_ERROR_MESSAGE));
    }

    // ========== Cancel order ==========

    @Test
    @WithAnonymousUser
    void markOrderAsCancelledShouldReturnUnauthorizedWithoutToken() throws Exception {
        performMarkOrderAsCancelled(ORDER_ID)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(UNAUTHORIZED_MESSAGE));

        verify(orderHandler, never()).markOrderAsCancelled(any());
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = CLIENT, mode = EnumSource.Mode.EXCLUDE)
    void markOrderAsCancelledShouldReturnForbiddenWhenUserIsNotClient(Role role) throws Exception {
        mockMvc.perform(patch(CANCELLED_URL, ORDER_ID).with(user(TEST_USER).roles(role.name())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(FORBIDDEN_MESSAGE));

        verify(orderHandler, never()).markOrderAsCancelled(any());
    }

    @Test
    void markOrderAsCancelledShouldReturnNoContentAndCallTheHandler() throws Exception {
        performMarkOrderAsCancelled(ORDER_ID)
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(orderHandler).markOrderAsCancelled(ORDER_ID);
    }

    @Test
    void markOrderAsCancelledShouldReturnNotFoundWhenOrderDoesNotExist() throws Exception {
        doThrow(new OrderNotFoundException(ORDER_NOT_FOUND_MESSAGE)).when(orderHandler).markOrderAsCancelled(ORDER_ID);

        performMarkOrderAsCancelled(ORDER_ID)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(ORDER_NOT_FOUND_MESSAGE));
    }

    @Test
    void markOrderAsCancelledShouldReturnForbiddenWhenOrderBelongsToAnotherClient() throws Exception {
        doThrow(new NotOrderOwnerException(NOT_ORDER_OWNER_MESSAGE)).when(orderHandler).markOrderAsCancelled(ORDER_ID);

        performMarkOrderAsCancelled(ORDER_ID)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value(NOT_ORDER_OWNER_MESSAGE));
    }

    @Test
    void markOrderAsCancelledShouldReturnConflictWhenOrderIsNotPending() throws Exception {
        doThrow(new InvalidOrderStatusTransitionException(ORDER_NOT_CANCELLABLE_MESSAGE))
                .when(orderHandler).markOrderAsCancelled(ORDER_ID);

        performMarkOrderAsCancelled(ORDER_ID)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(ORDER_NOT_CANCELLABLE_MESSAGE));
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    void markOrderAsCancelledShouldReturnBadRequestWhenOrderIdIsNotPositive(long orderId) throws Exception {
        performMarkOrderAsCancelled(orderId)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.orderId").value(ORDER_ID_POSITIVE_MESSAGE));

        verify(orderHandler, never()).markOrderAsCancelled(any());
    }

    @Test
    void markOrderAsCancelledShouldReturnBadRequestWhenOrderIdIsNotNumeric() throws Exception {
        mockMvc.perform(patch(CANCELLED_URL, "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(INVALID_PARAMETER_FORMAT_MESSAGE.formatted(ORDER_ID_PARAM)));

        verify(orderHandler, never()).markOrderAsCancelled(any());
    }

    @Test
    void markOrderAsCancelledShouldReturnInternalServerErrorOnUnexpectedException() throws Exception {
        doThrow(new IllegalStateException("unexpected")).when(orderHandler).markOrderAsCancelled(ORDER_ID);

        performMarkOrderAsCancelled(ORDER_ID)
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

    private ResultActions performGetOrders(Long restaurantId, String status, int page, int size) throws Exception {
        return mockMvc.perform(getOrdersRequest(restaurantId, status, page, size));
    }

    private static MockHttpServletRequestBuilder getOrdersRequest(Long restaurantId, String status, int page, int size) {
        return get(RESTAURANT_ORDERS_URL, restaurantId)
                .param(STATUS_PARAM, status)
                .param(PAGE_PARAM, String.valueOf(page))
                .param(SIZE_PARAM, String.valueOf(size));
    }

    private ResultActions performMarkOrderAsInPreparation(Long orderId) throws Exception {
        return mockMvc.perform(patch(IN_PREPARATION_URL, orderId));
    }

    private ResultActions performMarkOrderAsReady(Long orderId) throws Exception {
        return mockMvc.perform(patch(READY_URL, orderId));
    }

    private ResultActions performMarkOrderAsDelivered(Long orderId, String body) throws Exception {
        return mockMvc.perform(deliveredRequest(orderId, body));
    }

    private static MockHttpServletRequestBuilder deliveredRequest(Long orderId, String body) {
        return patch(DELIVERED_URL, orderId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    private ResultActions performMarkOrderAsCancelled(Long orderId) throws Exception {
        return mockMvc.perform(patch(CANCELLED_URL, orderId));
    }
}
