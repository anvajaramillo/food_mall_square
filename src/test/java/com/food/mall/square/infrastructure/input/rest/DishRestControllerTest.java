package com.food.mall.square.infrastructure.input.rest;

import com.food.mall.square.application.dto.builder.request.DishRequestDtoTestBuilder;
import com.food.mall.square.application.dto.builder.request.DishStatusRequestDtoTestBuilder;
import com.food.mall.square.application.dto.builder.response.DishResponseDtoTestBuilder;
import com.food.mall.square.application.dto.builder.request.DishUpdateRequestDtoTestBuilder;
import com.food.mall.square.application.dto.request.DishRequestDto;
import com.food.mall.square.application.dto.request.DishStatusRequestDto;
import com.food.mall.square.application.dto.request.DishUpdateRequestDto;
import com.food.mall.square.application.dto.response.DishResponseDto;
import com.food.mall.square.application.dto.response.PageResponseDto;
import com.food.mall.square.application.handler.IDishHandler;
import com.food.mall.square.domain.exception.NotRestaurantOwnerException;
import com.food.mall.square.domain.model.Role;
import com.food.mall.square.infrastructure.configuration.security.SecurityConfig;
import com.food.mall.square.infrastructure.exceptionhandler.SecurityErrorHandler;
import com.food.mall.square.infrastructure.out.jpa.exception.CategoryNotFoundException;
import com.food.mall.square.infrastructure.out.jpa.exception.DishNotFoundException;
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

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DishRestController.class)
@Import({SecurityConfig.class, SecurityErrorHandler.class})
@WithMockUser(roles = DishRestControllerTest.OWNER)
class DishRestControllerTest {

    // package-private so they can be used in annotations
    static final String OWNER = "OWNER";

    private static final String CREATE_DISH_URL = "/api/v1/dishes";

    private static final String VALIDATION_ERROR_MESSAGE = "La solicitud tiene datos inválidos";
    private static final String MALFORMED_REQUEST_MESSAGE = "El cuerpo de la solicitud no es válido o tiene un formato incorrecto";
    private static final String INTERNAL_ERROR_MESSAGE = "Ocurrió un error inesperado";
    private static final String PRICE_POSITIVE_MESSAGE = "El precio debe ser un número entero mayor a 0";
    private static final String NIT_PATTERN_MESSAGE = "El NIT del restaurante debe ser únicamente numérico";
    private static final String RESTAURANT_NOT_FOUND_MESSAGE = "Resturante no existe";
    private static final String CATEGORY_NOT_FOUND_MESSAGE = "Categoría no existe o no es válida";

    private static final String UPDATE_DISH_URL = "/api/v1/dishes/{id}";
    private static final Long DISH_ID = 1L;
    private static final Long NON_EXISTENT_DISH_ID = 999L;
    private static final String DISH_NOT_FOUND_MESSAGE = "El plato no existe";
    private static final String EMPTY_DESCRIPTION_MESSAGE = "La descripción no puede estar vacía";
    private static final String NO_FIELDS_MESSAGE = "Debe enviar al menos el precio o la descripción";
    private static final String INVALID_ID_MESSAGE = "El parámetro 'id' no tiene un formato válido";

    private static final String UNAUTHORIZED_MESSAGE = "Debes iniciar sesión para acceder a este recurso";
    private static final String FORBIDDEN_MESSAGE = "No tienes permisos para realizar esta acción";
    private static final String NOT_RESTAURANT_OWNER_MESSAGE = "No eres el propietario de este restaurante";

    // Token values: the JwtDecoder is mocked, so the text itself is never verified
    private static final String INVALID_TOKEN = "invalid.jwt.token";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String TEST_USER = "user";

    private static final String VALID_CREATE_JSON = DishRequestDtoTestBuilder.aDishRequest().toJson();
    private static final String VALID_UPDATE_JSON = DishUpdateRequestDtoTestBuilder.aDishUpdateRequest().toJson();
    private static final DishResponseDto DEFAULT_RESPONSE = DishResponseDtoTestBuilder.aDishResponse().build();

    private static final String DISH_STATUS_URL = "/api/v1/dishes/{id}/status";
    private static final String STATUS_REQUIRED_MESSAGE = "El estado del plato es obligatorio";
    private static final String VALID_DISABLE_JSON = DishStatusRequestDtoTestBuilder.aDisableRequest().toJson();

    static final String CLIENT = "CLIENT";

    private static final String DISHES_URL = "/api/v1/dishes";
    private static final String RESTAURANT_ID_PARAM = "restaurantId";
    private static final String CATEGORY_PARAM = "category";
    private static final String PAGE_PARAM = "page";
    private static final String SIZE_PARAM = "size";
    private static final String RESTAURANT_ID_MIN_MESSAGE = "El id del restaurante debe ser mayor a 0";
    private static final String PAGE_MIN_MESSAGE = "La página debe ser mayor o igual a 1";
    private static final String SIZE_MAX_MESSAGE = "El tamaño de página no puede ser mayor a 50";
    private static final String MISSING_PARAMETER_MESSAGE = "El parámetro '%s' es obligatorio";
    private static final String INVALID_PARAMETER_FORMAT_MESSAGE = "El parámetro '%s' no tiene un formato válido";
    private static final DishResponseDto MENU_DISH = DishResponseDtoTestBuilder.aMenuDishResponse().build();
    private static final PageResponseDto<DishResponseDto> MENU_PAGE =
            new PageResponseDto<>(List.of(MENU_DISH), 1, 10, 1, true, false);
    private static final PageResponseDto<DishResponseDto> EMPTY_PAGE =
            new PageResponseDto<>(List.of(), 100, 10, 0, false, true);

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private IDishHandler dishHandler;
    @MockitoBean
    private JwtDecoder jwtDecoder;

    // ---------- Security: create dish ----------

    @Test
    @WithAnonymousUser
    void createDishShouldReturnUnauthorizedWithoutToken() throws Exception {
        performCreateDish(VALID_CREATE_JSON)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value(UNAUTHORIZED_MESSAGE));

        verify(dishHandler, never()).createDish(any());
    }

    @Test
    @WithAnonymousUser
    void createDishShouldReturnUnauthorizedWhenTokenIsInvalid() throws Exception {
        when(jwtDecoder.decode(INVALID_TOKEN)).thenThrow(new BadJwtException("invalid signature"));

        mockMvc.perform(createDishRequest(VALID_CREATE_JSON)
                        .header(HttpHeaders.AUTHORIZATION, BEARER_PREFIX + INVALID_TOKEN))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(UNAUTHORIZED_MESSAGE));

        verify(dishHandler, never()).createDish(any());
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = OWNER, mode = EnumSource.Mode.EXCLUDE)
    void createDishShouldReturnForbiddenWhenUserIsNotOwner(Role role) throws Exception {
        mockMvc.perform(createDishRequest(VALID_CREATE_JSON)
                        .with(user(TEST_USER).roles(role.name())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value(FORBIDDEN_MESSAGE));

        verify(dishHandler, never()).createDish(any());
    }

    @Test
    void createDishShouldReturnForbiddenWhenOwnerIsNotOwnerOfTheRestaurant() throws Exception {
        when(dishHandler.createDish(any(DishRequestDto.class)))
                .thenThrow(new NotRestaurantOwnerException(NOT_RESTAURANT_OWNER_MESSAGE));

        performCreateDish(VALID_CREATE_JSON)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value(NOT_RESTAURANT_OWNER_MESSAGE));
    }

    // ---------- Security: update dish ----------

    @Test
    @WithAnonymousUser
    void updateDishShouldReturnUnauthorizedWithoutToken() throws Exception {
        performUpdateDish(DISH_ID, VALID_UPDATE_JSON)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(UNAUTHORIZED_MESSAGE));

        verify(dishHandler, never()).updateDish(anyLong(), any());
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = OWNER, mode = EnumSource.Mode.EXCLUDE)
    void updateDishShouldReturnForbiddenWhenUserIsNotOwner(Role role) throws Exception {
        mockMvc.perform(updateDishRequest(DISH_ID, VALID_UPDATE_JSON)
                        .with(user(TEST_USER).roles(role.name())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(FORBIDDEN_MESSAGE));

        verify(dishHandler, never()).updateDish(anyLong(), any());
    }

    @Test
    void updateDishShouldReturnForbiddenWhenOwnerIsNotOwnerOfTheRestaurant() throws Exception {
        when(dishHandler.updateDish(eq(DISH_ID), any(DishUpdateRequestDto.class)))
                .thenThrow(new NotRestaurantOwnerException(NOT_RESTAURANT_OWNER_MESSAGE));

        performUpdateDish(DISH_ID, VALID_UPDATE_JSON)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(NOT_RESTAURANT_OWNER_MESSAGE));
    }

    // ---------- Create dish ----------

    @Test
    void createDishShouldReturnCreated() throws Exception {
        when(dishHandler.createDish(any(DishRequestDto.class))).thenReturn(DEFAULT_RESPONSE);

        performCreateDish(VALID_CREATE_JSON)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(DEFAULT_RESPONSE.id()))
                .andExpect(jsonPath("$.name").value(DEFAULT_RESPONSE.name()))
                .andExpect(jsonPath("$.description").value(DEFAULT_RESPONSE.description()))
                .andExpect(jsonPath("$.price").value(DEFAULT_RESPONSE.price()))
                .andExpect(jsonPath("$.urlImage").value(DEFAULT_RESPONSE.urlImage()))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.categoryName").value(DEFAULT_RESPONSE.categoryName()))
                .andExpect(jsonPath("$.restaurantNit").value(DEFAULT_RESPONSE.restaurantNit()))
                .andExpect(jsonPath("$.restaurantName").value(DEFAULT_RESPONSE.restaurantName()));

        verify(dishHandler).createDish(any(DishRequestDto.class));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, -5000})
    void createDishShouldReturnBadRequestWhenPriceIsNotPositive(int price) throws Exception {
        String body = DishRequestDtoTestBuilder.aDishRequest().withPrice(price).toJson();

        performCreateDish(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(VALIDATION_ERROR_MESSAGE))
                .andExpect(jsonPath("$.errors.price").value(PRICE_POSITIVE_MESSAGE));

        verify(dishHandler, never()).createDish(any());
    }

    @Test
    void createDishShouldReturnBadRequestWhenPriceHasDecimals() throws Exception {
        String body = VALID_CREATE_JSON.replace("\"price\": 32000", "\"price\": 32000.5");

        performCreateDish(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(MALFORMED_REQUEST_MESSAGE));

        verify(dishHandler, never()).createDish(any());
    }

    @Test
    void createDishShouldReturnBadRequestWhenNitIsNotNumeric() throws Exception {
        String body = DishRequestDtoTestBuilder.aDishRequest().withRestaurantNit("90A123").toJson();

        performCreateDish(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.restaurantNit").value(NIT_PATTERN_MESSAGE));

        verify(dishHandler, never()).createDish(any());
    }

    @Test
    void createDishShouldReturnBadRequestWhenRequiredFieldsAreMissing() throws Exception {
        String body = DishRequestDtoTestBuilder.aDishRequest()
                .withName(null)
                .withDescription(null)
                .withPrice(null)
                .withUrlImage(null)
                .withCategoryName(null)
                .withRestaurantNit(null)
                .toJson();

        performCreateDish(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.name").value("El nombre es obligatorio"))
                .andExpect(jsonPath("$.errors.description").value("La descripción es obligatoria"))
                .andExpect(jsonPath("$.errors.price").value("El precio es obligatorio"))
                .andExpect(jsonPath("$.errors.urlImage").value("La URL de la imagen es obligatoria"))
                .andExpect(jsonPath("$.errors.categoryName").value("La categoría es obligatoria"))
                .andExpect(jsonPath("$.errors.restaurantNit").value("El NIT del restaurante es obligatorio"));

        verify(dishHandler, never()).createDish(any());
    }

    @Test
    void createDishShouldReturnNotFoundWhenRestaurantDoesNotExist() throws Exception {
        when(dishHandler.createDish(any(DishRequestDto.class)))
                .thenThrow(new RestaurantNotFoundException(RESTAURANT_NOT_FOUND_MESSAGE));

        performCreateDish(VALID_CREATE_JSON)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(RESTAURANT_NOT_FOUND_MESSAGE));
    }

    @Test
    void createDishShouldReturnNotFoundWhenCategoryDoesNotExist() throws Exception {
        when(dishHandler.createDish(any(DishRequestDto.class)))
                .thenThrow(new CategoryNotFoundException(CATEGORY_NOT_FOUND_MESSAGE));

        performCreateDish(VALID_CREATE_JSON)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(CATEGORY_NOT_FOUND_MESSAGE));
    }

    @Test
    void createDishShouldReturnInternalServerErrorOnUnexpectedException() throws Exception {
        when(dishHandler.createDish(any(DishRequestDto.class)))
                .thenThrow(new IllegalStateException("unexpected"));

        performCreateDish(VALID_CREATE_JSON)
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value(INTERNAL_ERROR_MESSAGE));
    }

    // ---------- Update dish ----------

    @Test
    void updateDishShouldReturnOkWhenBothFieldsAreSent() throws Exception {
        // Specific response with the updated values, different from DEFAULT_RESPONSE
        DishResponseDto response = DishResponseDtoTestBuilder.aDishResponse()
                .withPrice(DishUpdateRequestDtoTestBuilder.NEW_PRICE)
                .withDescription(DishUpdateRequestDtoTestBuilder.NEW_DESCRIPTION)
                .build();
        when(dishHandler.updateDish(eq(DISH_ID), any(DishUpdateRequestDto.class))).thenReturn(response);

        performUpdateDish(DISH_ID, VALID_UPDATE_JSON)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(response.id()))
                .andExpect(jsonPath("$.price").value(response.price()))
                .andExpect(jsonPath("$.description").value(response.description()));

        verify(dishHandler).updateDish(eq(DISH_ID), any(DishUpdateRequestDto.class));
    }

    @Test
    void updateDishShouldReturnOkWhenOnlyPriceIsSent() throws Exception {
        when(dishHandler.updateDish(eq(DISH_ID), any(DishUpdateRequestDto.class))).thenReturn(DEFAULT_RESPONSE);

        performUpdateDish(DISH_ID, DishUpdateRequestDtoTestBuilder.aPriceUpdateRequest().toJson())
                .andExpect(status().isOk());

        verify(dishHandler).updateDish(eq(DISH_ID), any(DishUpdateRequestDto.class));
    }

    @Test
    void updateDishShouldReturnOkWhenOnlyDescriptionIsSent() throws Exception {
        when(dishHandler.updateDish(eq(DISH_ID), any(DishUpdateRequestDto.class))).thenReturn(DEFAULT_RESPONSE);

        performUpdateDish(DISH_ID, DishUpdateRequestDtoTestBuilder.aDescriptionUpdateRequest().toJson())
                .andExpect(status().isOk());

        verify(dishHandler).updateDish(eq(DISH_ID), any(DishUpdateRequestDto.class));
    }

    @Test
    void updateDishShouldReturnBadRequestWhenNoFieldIsSent() throws Exception {
        performUpdateDish(DISH_ID, DishUpdateRequestDtoTestBuilder.anEmptyUpdateRequest().toJson())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(VALIDATION_ERROR_MESSAGE))
                .andExpect(jsonPath("$.errors.anyFieldPresent").value(NO_FIELDS_MESSAGE));

        verify(dishHandler, never()).updateDish(anyLong(), any());
    }

    @Test
    void updateDishShouldReturnBadRequestWhenBothFieldsAreExplicitNull() throws Exception {
        performUpdateDish(DISH_ID, "{\"price\": null, \"description\": null}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.anyFieldPresent").value(NO_FIELDS_MESSAGE));

        verify(dishHandler, never()).updateDish(anyLong(), any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void updateDishShouldReturnBadRequestWhenDescriptionIsBlank(String description) throws Exception {
        String body = DishUpdateRequestDtoTestBuilder.aDescriptionUpdateRequest()
                .withDescription(description)
                .toJson();

        performUpdateDish(DISH_ID, body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.description").value(EMPTY_DESCRIPTION_MESSAGE));

        verify(dishHandler, never()).updateDish(anyLong(), any());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, -5000})
    void updateDishShouldReturnBadRequestWhenPriceIsNotPositive(int price) throws Exception {
        String body = DishUpdateRequestDtoTestBuilder.aPriceUpdateRequest().withPrice(price).toJson();

        performUpdateDish(DISH_ID, body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.price").value(PRICE_POSITIVE_MESSAGE));

        verify(dishHandler, never()).updateDish(anyLong(), any());
    }

    @Test
    void updateDishShouldReturnBadRequestWhenPriceHasDecimals() throws Exception {
        performUpdateDish(DISH_ID, "{\"price\": 35000.5}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(MALFORMED_REQUEST_MESSAGE));

        verify(dishHandler, never()).updateDish(anyLong(), any());
    }

    @Test
    void updateDishShouldReturnBadRequestWhenIdIsNotNumeric() throws Exception {
        performUpdateDish("abc", VALID_UPDATE_JSON)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(INVALID_ID_MESSAGE));

        verify(dishHandler, never()).updateDish(anyLong(), any());
    }

    @Test
    void updateDishShouldReturnNotFoundWhenDishDoesNotExist() throws Exception {
        when(dishHandler.updateDish(eq(NON_EXISTENT_DISH_ID), any(DishUpdateRequestDto.class)))
                .thenThrow(new DishNotFoundException(DISH_NOT_FOUND_MESSAGE));

        performUpdateDish(NON_EXISTENT_DISH_ID, VALID_UPDATE_JSON)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(DISH_NOT_FOUND_MESSAGE));
    }

    // ---------- Security: change dish status ----------

    @Test
    @WithAnonymousUser
    void changeDishStatusShouldReturnUnauthorizedWithoutToken() throws Exception {
        performChangeDishStatus(DISH_ID, VALID_DISABLE_JSON)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(UNAUTHORIZED_MESSAGE));

        verify(dishHandler, never()).changeDishStatus(anyLong(), any());
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = OWNER, mode = EnumSource.Mode.EXCLUDE)
    void changeDishStatusShouldReturnForbiddenWhenUserIsNotOwner(Role role) throws Exception {
        mockMvc.perform(changeDishStatusRequest(DISH_ID, VALID_DISABLE_JSON)
                        .with(user(TEST_USER).roles(role.name())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(FORBIDDEN_MESSAGE));

        verify(dishHandler, never()).changeDishStatus(anyLong(), any());
    }

    @Test
    void changeDishStatusShouldReturnForbiddenWhenOwnerIsNotOwnerOfTheRestaurant() throws Exception {
        when(dishHandler.changeDishStatus(eq(DISH_ID), any(DishStatusRequestDto.class)))
                .thenThrow(new NotRestaurantOwnerException(NOT_RESTAURANT_OWNER_MESSAGE));

        performChangeDishStatus(DISH_ID, VALID_DISABLE_JSON)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(NOT_RESTAURANT_OWNER_MESSAGE));
    }

    // ---------- Change dish status ----------

    @Test
    void changeDishStatusShouldReturnOkWhenDishIsDisabled() throws Exception {
        DishResponseDto response = DishResponseDtoTestBuilder.aDishResponse().withActive(false).build();
        when(dishHandler.changeDishStatus(eq(DISH_ID), any(DishStatusRequestDto.class))).thenReturn(response);

        performChangeDishStatus(DISH_ID, VALID_DISABLE_JSON)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(response.id()))
                .andExpect(jsonPath("$.active").value(false));

        verify(dishHandler).changeDishStatus(DISH_ID, DishStatusRequestDtoTestBuilder.aDisableRequest().build());
    }

    @Test
    void changeDishStatusShouldReturnOkWhenDishIsEnabled() throws Exception {
        when(dishHandler.changeDishStatus(eq(DISH_ID), any(DishStatusRequestDto.class))).thenReturn(DEFAULT_RESPONSE);

        performChangeDishStatus(DISH_ID, DishStatusRequestDtoTestBuilder.anEnableRequest().toJson())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));

        verify(dishHandler).changeDishStatus(DISH_ID, DishStatusRequestDtoTestBuilder.anEnableRequest().build());
    }

    @Test
    void changeDishStatusShouldReturnBadRequestWhenActiveIsMissing() throws Exception {
        performChangeDishStatus(DISH_ID, DishStatusRequestDtoTestBuilder.aDisableRequest().withActive(null).toJson())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(VALIDATION_ERROR_MESSAGE))
                .andExpect(jsonPath("$.errors.active").value(STATUS_REQUIRED_MESSAGE));

        verify(dishHandler, never()).changeDishStatus(anyLong(), any());
    }

    @Test
    void changeDishStatusShouldReturnBadRequestWhenActiveIsExplicitNull() throws Exception {
        performChangeDishStatus(DISH_ID, "{\"active\": null}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.active").value(STATUS_REQUIRED_MESSAGE));

        verify(dishHandler, never()).changeDishStatus(anyLong(), any());
    }

    @Test
    void changeDishStatusShouldReturnBadRequestWhenActiveIsNotBoolean() throws Exception {
        performChangeDishStatus(DISH_ID, "{\"active\": \"abc\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(MALFORMED_REQUEST_MESSAGE));

        verify(dishHandler, never()).changeDishStatus(anyLong(), any());
    }

    @Test
    void changeDishStatusShouldReturnBadRequestWhenIdIsNotNumeric() throws Exception {
        performChangeDishStatus("abc", VALID_DISABLE_JSON)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(INVALID_ID_MESSAGE));

        verify(dishHandler, never()).changeDishStatus(anyLong(), any());
    }

    @Test
    void changeDishStatusShouldReturnNotFoundWhenDishDoesNotExist() throws Exception {
        when(dishHandler.changeDishStatus(eq(NON_EXISTENT_DISH_ID), any(DishStatusRequestDto.class)))
                .thenThrow(new DishNotFoundException(DISH_NOT_FOUND_MESSAGE));

        performChangeDishStatus(NON_EXISTENT_DISH_ID, VALID_DISABLE_JSON)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(DISH_NOT_FOUND_MESSAGE));
    }

    // ---------- Security: get dishes by restaurant ----------

    @Test
    @WithAnonymousUser
    void getDishesByRestaurantShouldReturnUnauthorizedWithoutToken() throws Exception {
        mockMvc.perform(getDishesRequest("15", null, "1", "10"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(UNAUTHORIZED_MESSAGE));

        verify(dishHandler, never()).getDishesByRestaurant(any(), any(), anyInt(), anyInt());
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = CLIENT, mode = EnumSource.Mode.EXCLUDE)
    void getDishesByRestaurantShouldReturnForbiddenWhenUserIsNotClient(Role role) throws Exception {
        mockMvc.perform(getDishesRequest("15", null, "1", "10")
                        .with(user(TEST_USER).roles(role.name())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(FORBIDDEN_MESSAGE));

        verify(dishHandler, never()).getDishesByRestaurant(any(), any(), anyInt(), anyInt());
    }

    // ---------- Get dishes by restaurant ----------

    @Test
    @WithMockUser(roles = CLIENT)
    void getDishesByRestaurantShouldReturnMenuFieldsOnly() throws Exception {
        when(dishHandler.getDishesByRestaurant(15L, null, 1, 10)).thenReturn(MENU_PAGE);

        mockMvc.perform(getDishesRequest("15", null, "1", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value(MENU_DISH.name()))
                .andExpect(jsonPath("$.content[0].description").value(MENU_DISH.description()))
                .andExpect(jsonPath("$.content[0].price").value(MENU_DISH.price()))
                .andExpect(jsonPath("$.content[0].urlImage").value(MENU_DISH.urlImage()))
                .andExpect(jsonPath("$.content[0].categoryName").value(MENU_DISH.categoryName()))
                .andExpect(jsonPath("$.content[0].restaurantName").value(MENU_DISH.restaurantName()))
                // @JsonInclude(NON_NULL): null fields are not serialized
                .andExpect(jsonPath("$.content[0].id").doesNotExist())
                .andExpect(jsonPath("$.content[0].active").doesNotExist())
                .andExpect(jsonPath("$.content[0].restaurantNit").doesNotExist());

        // category not sent -> null reaches the handler
        verify(dishHandler).getDishesByRestaurant(15L, null, 1, 10);
    }

    @Test
    @WithMockUser(roles = CLIENT)
    void getDishesByRestaurantShouldReturnPaginationInfo() throws Exception {
        when(dishHandler.getDishesByRestaurant(15L, null, 1, 10)).thenReturn(MENU_PAGE);

        mockMvc.perform(getDishesRequest("15", null, "1", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(MENU_PAGE.page()))
                .andExpect(jsonPath("$.size").value(MENU_PAGE.size()))
                .andExpect(jsonPath("$.numberOfElements").value(MENU_PAGE.numberOfElements()))
                .andExpect(jsonPath("$.first").value(MENU_PAGE.first()))
                .andExpect(jsonPath("$.last").value(MENU_PAGE.last()));
    }

    @Test
    @WithMockUser(roles = CLIENT)
    void getDishesByRestaurantShouldPassCategoryFilterToHandler() throws Exception {
        when(dishHandler.getDishesByRestaurant(15L, "POSTRES", 2, 5)).thenReturn(MENU_PAGE);

        mockMvc.perform(getDishesRequest("15", "POSTRES", "2", "5"))
                .andExpect(status().isOk());

        verify(dishHandler).getDishesByRestaurant(15L, "POSTRES", 2, 5);
    }

    @Test
    @WithMockUser(roles = CLIENT)
    void getDishesByRestaurantShouldReturnEmptyContentWhenThereAreNoDishes() throws Exception {
        when(dishHandler.getDishesByRestaurant(15L, null, 100, 10)).thenReturn(EMPTY_PAGE);

        mockMvc.perform(getDishesRequest("15", null, "100", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.numberOfElements").value(0))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    @WithMockUser(roles = CLIENT)
    void getDishesByRestaurantShouldReturnNotFoundWhenRestaurantDoesNotExist() throws Exception {
        when(dishHandler.getDishesByRestaurant(99999L, null, 1, 10))
                .thenThrow(new RestaurantNotFoundException(RESTAURANT_NOT_FOUND_MESSAGE));

        mockMvc.perform(getDishesRequest("99999", null, "1", "10"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(RESTAURANT_NOT_FOUND_MESSAGE));
    }

    @Test
    @WithMockUser(roles = CLIENT)
    void getDishesByRestaurantShouldReturnNotFoundWhenCategoryDoesNotExist() throws Exception {
        when(dishHandler.getDishesByRestaurant(15L, "NO_EXISTE", 1, 10))
                .thenThrow(new CategoryNotFoundException(CATEGORY_NOT_FOUND_MESSAGE));

        mockMvc.perform(getDishesRequest("15", "NO_EXISTE", "1", "10"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(CATEGORY_NOT_FOUND_MESSAGE));
    }

    @ParameterizedTest
    @ValueSource(strings = {RESTAURANT_ID_PARAM, PAGE_PARAM, SIZE_PARAM})
    @WithMockUser(roles = CLIENT)
    void getDishesByRestaurantShouldReturnBadRequestWhenRequiredParamIsMissing(String missingParam) throws Exception {
        String restaurantId = RESTAURANT_ID_PARAM.equals(missingParam) ? null : "15";
        String page = PAGE_PARAM.equals(missingParam) ? null : "1";
        String size = SIZE_PARAM.equals(missingParam) ? null : "10";

        mockMvc.perform(getDishesRequest(restaurantId, null, page, size))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(MISSING_PARAMETER_MESSAGE.formatted(missingParam)));

        verify(dishHandler, never()).getDishesByRestaurant(any(), any(), anyInt(), anyInt());
    }

    @Test
    @WithMockUser(roles = CLIENT)
    void getDishesByRestaurantShouldReturnBadRequestWhenRestaurantIdIsNotPositive() throws Exception {
        mockMvc.perform(getDishesRequest("0", null, "1", "10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.restaurantId").value(RESTAURANT_ID_MIN_MESSAGE));

        verify(dishHandler, never()).getDishesByRestaurant(any(), any(), anyInt(), anyInt());
    }

    @Test
    @WithMockUser(roles = CLIENT)
    void getDishesByRestaurantShouldReturnBadRequestWhenPageIsLessThanOne() throws Exception {
        mockMvc.perform(getDishesRequest("15", null, "0", "10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.page").value(PAGE_MIN_MESSAGE));

        verify(dishHandler, never()).getDishesByRestaurant(any(), any(), anyInt(), anyInt());
    }

    @Test
    @WithMockUser(roles = CLIENT)
    void getDishesByRestaurantShouldReturnBadRequestWhenSizeExceedsMaximum() throws Exception {
        mockMvc.perform(getDishesRequest("15", null, "1", "51"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.size").value(SIZE_MAX_MESSAGE));

        verify(dishHandler, never()).getDishesByRestaurant(any(), any(), anyInt(), anyInt());
    }

    @Test
    @WithMockUser(roles = CLIENT)
    void getDishesByRestaurantShouldReturnBadRequestWhenRestaurantIdIsNotNumeric() throws Exception {
        mockMvc.perform(getDishesRequest("abc", null, "1", "10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(INVALID_PARAMETER_FORMAT_MESSAGE.formatted(RESTAURANT_ID_PARAM)));

        verify(dishHandler, never()).getDishesByRestaurant(any(), any(), anyInt(), anyInt());
    }

    // ---------- Helpers ----------

    private ResultActions performCreateDish(String body) throws Exception {
        return mockMvc.perform(createDishRequest(body));
    }

    private ResultActions performUpdateDish(Object id, String body) throws Exception {
        return mockMvc.perform(updateDishRequest(id, body));
    }

    private static MockHttpServletRequestBuilder createDishRequest(String body) {
        return post(CREATE_DISH_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    private static MockHttpServletRequestBuilder updateDishRequest(Object id, String body) {
        return patch(UPDATE_DISH_URL, id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    private ResultActions performChangeDishStatus(Object id, String body) throws Exception {
        return mockMvc.perform(changeDishStatusRequest(id, body));
    }

    private static MockHttpServletRequestBuilder changeDishStatusRequest(Object id, String body) {
        return patch(DISH_STATUS_URL, id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    private static MockHttpServletRequestBuilder getDishesRequest(String restaurantId, String category,
                                                                  String page, String size) {
        MockHttpServletRequestBuilder request = get(DISHES_URL);
        addParamIfPresent(request, RESTAURANT_ID_PARAM, restaurantId);
        addParamIfPresent(request, CATEGORY_PARAM, category);
        addParamIfPresent(request, PAGE_PARAM, page);
        addParamIfPresent(request, SIZE_PARAM, size);
        return request;
    }

    private static void addParamIfPresent(MockHttpServletRequestBuilder request, String name, String value) {
        if (value != null) {
            request.param(name, value);
        }
    }
}
