package com.food.mall.square.infrastructure.input.rest;

import com.food.mall.square.application.dto.builder.request.RestaurantRequestDtoTestBuilder;
import com.food.mall.square.application.dto.builder.response.RestaurantResponseDtoTestBuilder;
import com.food.mall.square.application.dto.request.RestaurantRequestDto;
import com.food.mall.square.application.dto.response.PageResponseDto;
import com.food.mall.square.application.dto.response.RestaurantResponseDto;
import com.food.mall.square.application.handler.IRestaurantHandler;
import com.food.mall.square.domain.exception.InvalidRoleException;
import com.food.mall.square.domain.exception.InvalidUserException;
import com.food.mall.square.domain.model.Role;
import com.food.mall.square.infrastructure.configuration.security.SecurityConfig;
import com.food.mall.square.infrastructure.exceptionhandler.SecurityErrorHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.net.ConnectException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RestaurantRestController.class)
@Import({SecurityConfig.class, SecurityErrorHandler.class})
@WithMockUser(roles = RestaurantRestControllerTest.ADMINISTRATOR)
class RestaurantRestControllerTest {

    // package-private so they can be used in annotations
    static final String ADMINISTRATOR = "ADMINISTRATOR";

    private static final String CREATE_RESTAURANT_URL = "/api/v1/restaurants";

    private static final String VALIDATION_ERROR_MESSAGE = "La solicitud tiene datos inválidos";
    private static final String MALFORMED_REQUEST_MESSAGE = "El cuerpo de la solicitud no es válido o tiene un formato incorrecto";
    private static final String DATA_CONFLICT_MESSAGE = "Ya existe un registro con esos datos";
    private static final String USERS_SERVICE_UNAVAILABLE_MESSAGE = "El servicio de usuarios no está disponible";
    private static final String INTERNAL_ERROR_MESSAGE = "Ocurrió un error inesperado";
    private static final String INVALID_USER_MESSAGE = "el propietario id no es valido o no existe";
    private static final String INVALID_ROLE_MESSAGE = "rol invalido para asignar un restaurante, debe ser propietario";
    private static final String UNAUTHORIZED_MESSAGE = "Debes iniciar sesión para acceder a este recurso";
    private static final String FORBIDDEN_MESSAGE = "No tienes permisos para realizar esta acción";
    static final String CLIENT = "CLIENT";
    private static final String RESTAURANTS_URL = "/api/v1/restaurants";
    private static final String PAGE_PARAM = "page";
    private static final String SIZE_PARAM = "size";
    private static final String PAGE_MIN_MESSAGE = "La página debe ser mayor o igual a 1";
    private static final String SIZE_MIN_MESSAGE = "El tamaño de página debe ser mayor o igual a 1";
    private static final String SIZE_MAX_MESSAGE = "El tamaño de página no puede ser mayor a 50";
    private static final String MISSING_PARAMETER_MESSAGE = "El parámetro '%s' es obligatorio";
    private static final String INVALID_PARAMETER_MESSAGE = "El parámetro '%s' no tiene un formato válido";
    private static final RestaurantResponseDto SUMMARY =
            RestaurantResponseDtoTestBuilder.aRestaurantSummaryResponse().build();
    private static final PageResponseDto<RestaurantResponseDto> SUMMARY_PAGE =
            new PageResponseDto<>(List.of(SUMMARY), 1, 10, 1, true, false);
    private static final PageResponseDto<RestaurantResponseDto> EMPTY_PAGE =
            new PageResponseDto<>(List.of(), 100, 10, 0, false, true);

    private static final String INVALID_TOKEN = "invalid.jwt.token";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String TEST_USER = "user";

    // Immutable fixtures (String and record) shared by every test
    private static final String VALID_REQUEST_JSON = RestaurantRequestDtoTestBuilder.aRestaurantRequest().toJson();
    private static final RestaurantResponseDto DEFAULT_RESPONSE = RestaurantResponseDtoTestBuilder.aRestaurantResponse().build();

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private IRestaurantHandler restaurantHandler;
    @MockitoBean
    private JwtDecoder jwtDecoder;

    // ---------- Security ----------

    @Test
    @WithAnonymousUser
    void createRestaurantShouldReturnUnauthorizedWithoutToken() throws Exception {
        performCreateRestaurant(VALID_REQUEST_JSON)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value(UNAUTHORIZED_MESSAGE));

        verify(restaurantHandler, never()).createRestaurant(any());
    }

    @Test
    @WithAnonymousUser
    void createRestaurantShouldReturnUnauthorizedWhenTokenIsInvalid() throws Exception {
        when(jwtDecoder.decode(INVALID_TOKEN)).thenThrow(new BadJwtException("invalid signature"));

        mockMvc.perform(createRestaurantRequest(VALID_REQUEST_JSON)
                        .header(HttpHeaders.AUTHORIZATION, BEARER_PREFIX + INVALID_TOKEN))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(UNAUTHORIZED_MESSAGE));

        verify(restaurantHandler, never()).createRestaurant(any());
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = ADMINISTRATOR, mode = EnumSource.Mode.EXCLUDE)
    void createRestaurantShouldReturnForbiddenWhenUserIsNotAdministrator(Role role) throws Exception {
        mockMvc.perform(createRestaurantRequest(VALID_REQUEST_JSON)
                        .with(user(TEST_USER).roles(role.name())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value(FORBIDDEN_MESSAGE));

        verify(restaurantHandler, never()).createRestaurant(any());
    }

    // ---------- Create restaurant ----------

    @Test
    void createRestaurantShouldReturnCreated() throws Exception {
        when(restaurantHandler.createRestaurant(any(RestaurantRequestDto.class))).thenReturn(DEFAULT_RESPONSE);

        performCreateRestaurant(VALID_REQUEST_JSON)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(DEFAULT_RESPONSE.id()))
                .andExpect(jsonPath("$.name").value(DEFAULT_RESPONSE.name()))
                .andExpect(jsonPath("$.nit").value(DEFAULT_RESPONSE.nit()))
                .andExpect(jsonPath("$.address").value(DEFAULT_RESPONSE.address()))
                .andExpect(jsonPath("$.phoneNumber").value(DEFAULT_RESPONSE.phoneNumber()))
                .andExpect(jsonPath("$.urlLogo").value(DEFAULT_RESPONSE.urlLogo()))
                .andExpect(jsonPath("$.ownerId").value(DEFAULT_RESPONSE.ownerId()));

        verify(restaurantHandler).createRestaurant(any(RestaurantRequestDto.class));
    }

    @Test
    void createRestaurantShouldReturnBadRequestWhenNameHasOnlyNumbers() throws Exception {
        String body = RestaurantRequestDtoTestBuilder.aRestaurantRequest().withName("12345").toJson();

        performCreateRestaurant(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(VALIDATION_ERROR_MESSAGE))
                .andExpect(jsonPath("$.errors.name").value("El nombre no puede contener solo números"));

        verify(restaurantHandler, never()).createRestaurant(any());
    }

    @Test
    void createRestaurantShouldReturnBadRequestWhenNitIsNotNumeric() throws Exception {
        String body = RestaurantRequestDtoTestBuilder.aRestaurantRequest().withNit("90A123").toJson();

        performCreateRestaurant(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.nit").value("El NIT debe ser únicamente numérico"));

        verify(restaurantHandler, never()).createRestaurant(any());
    }

    @Test
    void createRestaurantShouldReturnBadRequestWhenPhoneIsTooLong() throws Exception {
        String body = RestaurantRequestDtoTestBuilder.aRestaurantRequest().withPhoneNumber("+57300569832511").toJson();

        performCreateRestaurant(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.phoneNumber").exists());

        verify(restaurantHandler, never()).createRestaurant(any());
    }

    @Test
    void createRestaurantShouldReturnBadRequestWhenRequiredFieldsAreMissing() throws Exception {
        String body = RestaurantRequestDtoTestBuilder.aRestaurantRequest()
                .withName(null)
                .withNit(null)
                .withAddress(null)
                .withPhoneNumber(null)
                .withUrlLogo(null)
                .withOwnerId(null)
                .toJson();

        performCreateRestaurant(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.nit").exists())
                .andExpect(jsonPath("$.errors.address").exists())
                .andExpect(jsonPath("$.errors.phoneNumber").exists())
                .andExpect(jsonPath("$.errors.urlLogo").exists())
                .andExpect(jsonPath("$.errors.ownerId").value("El id del propietario es obligatorio"));

        verify(restaurantHandler, never()).createRestaurant(any());
    }

    @Test
    void createRestaurantShouldReturnBadRequestWhenOwnerIdIsNotPositive() throws Exception {
        String body = RestaurantRequestDtoTestBuilder.aRestaurantRequest().withOwnerId(0L).toJson();

        performCreateRestaurant(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").value("El id del propietario debe ser mayor a 0"));

        verify(restaurantHandler, never()).createRestaurant(any());
    }

    @Test
    void createRestaurantShouldReturnBadRequestWhenBodyIsMalformed() throws Exception {
        String body = VALID_REQUEST_JSON.replace("\"ownerId\": 2", "\"ownerId\": \"abc\"");

        performCreateRestaurant(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(MALFORMED_REQUEST_MESSAGE));

        verify(restaurantHandler, never()).createRestaurant(any());
    }

    @Test
    void createRestaurantShouldReturnNotFoundWhenOwnerDoesNotExist() throws Exception {
        when(restaurantHandler.createRestaurant(any(RestaurantRequestDto.class)))
                .thenThrow(new InvalidUserException(INVALID_USER_MESSAGE));

        performCreateRestaurant(VALID_REQUEST_JSON)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(INVALID_USER_MESSAGE));
    }

    @Test
    void createRestaurantShouldReturnBadRequestWhenUserIsNotOwner() throws Exception {
        when(restaurantHandler.createRestaurant(any(RestaurantRequestDto.class)))
                .thenThrow(new InvalidRoleException(INVALID_ROLE_MESSAGE));

        performCreateRestaurant(VALID_REQUEST_JSON)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(INVALID_ROLE_MESSAGE));
    }

    @Test
    void createRestaurantShouldReturnConflictWhenNitIsDuplicated() throws Exception {
        when(restaurantHandler.createRestaurant(any(RestaurantRequestDto.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate nit"));

        performCreateRestaurant(VALID_REQUEST_JSON)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(DATA_CONFLICT_MESSAGE));
    }

    @Test
    void createRestaurantShouldReturnServiceUnavailableWhenUsersServiceIsUnreachable() throws Exception {
        WebClientRequestException unreachable = new WebClientRequestException(
                new ConnectException("Connection refused"), HttpMethod.GET,
                URI.create("http://localhost:8081/api/v1/users/2"), new HttpHeaders());
        when(restaurantHandler.createRestaurant(any(RestaurantRequestDto.class))).thenThrow(unreachable);

        performCreateRestaurant(VALID_REQUEST_JSON)
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value(USERS_SERVICE_UNAVAILABLE_MESSAGE));
    }

    @Test
    void createRestaurantShouldReturnServiceUnavailableWhenUsersServiceFails() throws Exception {
        WebClientResponseException serverError = WebClientResponseException.create(
                HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error",
                new HttpHeaders(), new byte[0], StandardCharsets.UTF_8, null);
        when(restaurantHandler.createRestaurant(any(RestaurantRequestDto.class))).thenThrow(serverError);

        performCreateRestaurant(VALID_REQUEST_JSON)
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value(USERS_SERVICE_UNAVAILABLE_MESSAGE));
    }

    @Test
    void createRestaurantShouldReturnInternalServerErrorOnUnexpectedException() throws Exception {
        when(restaurantHandler.createRestaurant(any(RestaurantRequestDto.class)))
                .thenThrow(new IllegalStateException("unexpected"));

        performCreateRestaurant(VALID_REQUEST_JSON)
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value(INTERNAL_ERROR_MESSAGE));
    }

    // ---------- Security: get restaurants ----------

    @Test
    @WithAnonymousUser
    void getRestaurantsShouldReturnUnauthorizedWithoutToken() throws Exception {
        mockMvc.perform(getRestaurantsRequest("1", "10"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(UNAUTHORIZED_MESSAGE));

        verify(restaurantHandler, never()).getRestaurants(anyInt(), anyInt());
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = CLIENT, mode = EnumSource.Mode.EXCLUDE)
    void getRestaurantsShouldReturnForbiddenWhenUserIsNotClient(Role role) throws Exception {
        mockMvc.perform(getRestaurantsRequest("1", "10")
                        .with(user(TEST_USER).roles(role.name())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(FORBIDDEN_MESSAGE));

        verify(restaurantHandler, never()).getRestaurants(anyInt(), anyInt());
    }

    // ---------- Get restaurants ----------

    @Test
    @WithMockUser(roles = CLIENT)
    void getRestaurantsShouldReturnOnlyNameAndUrlLogo() throws Exception {
        when(restaurantHandler.getRestaurants(1, 10)).thenReturn(SUMMARY_PAGE);

        mockMvc.perform(getRestaurantsRequest("1", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value(SUMMARY.name()))
                .andExpect(jsonPath("$.content[0].urlLogo").value(SUMMARY.urlLogo()))
                // @JsonInclude(NON_NULL): null fields are not serialized
                .andExpect(jsonPath("$.content[0].id").doesNotExist())
                .andExpect(jsonPath("$.content[0].nit").doesNotExist())
                .andExpect(jsonPath("$.content[0].address").doesNotExist())
                .andExpect(jsonPath("$.content[0].phoneNumber").doesNotExist())
                .andExpect(jsonPath("$.content[0].ownerId").doesNotExist());

        verify(restaurantHandler).getRestaurants(1, 10);
    }

    @Test
    @WithMockUser(roles = CLIENT)
    void getRestaurantsShouldReturnPaginationInfo() throws Exception {
        when(restaurantHandler.getRestaurants(1, 10)).thenReturn(SUMMARY_PAGE);

        mockMvc.perform(getRestaurantsRequest("1", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(SUMMARY_PAGE.page()))
                .andExpect(jsonPath("$.size").value(SUMMARY_PAGE.size()))
                .andExpect(jsonPath("$.numberOfElements").value(SUMMARY_PAGE.numberOfElements()))
                .andExpect(jsonPath("$.first").value(SUMMARY_PAGE.first()))
                .andExpect(jsonPath("$.last").value(SUMMARY_PAGE.last()));
    }

    @Test
    @WithMockUser(roles = CLIENT)
    void getRestaurantsShouldReturnEmptyContentWhenPageHasNoData() throws Exception {
        when(restaurantHandler.getRestaurants(100, 10)).thenReturn(EMPTY_PAGE);

        mockMvc.perform(getRestaurantsRequest("100", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.numberOfElements").value(0))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    @WithMockUser(roles = CLIENT)
    void getRestaurantsShouldAcceptMaximumPageSize() throws Exception {
        when(restaurantHandler.getRestaurants(1, 50)).thenReturn(SUMMARY_PAGE);

        mockMvc.perform(getRestaurantsRequest("1", "50"))
                .andExpect(status().isOk());

        verify(restaurantHandler).getRestaurants(1, 50);
    }

    @ParameterizedTest
    @ValueSource(strings = {PAGE_PARAM, SIZE_PARAM})
    @WithMockUser(roles = CLIENT)
    void getRestaurantsShouldReturnBadRequestWhenParamIsMissing(String missingParam) throws Exception {
        String page = PAGE_PARAM.equals(missingParam) ? null : "1";
        String size = SIZE_PARAM.equals(missingParam) ? null : "10";

        mockMvc.perform(getRestaurantsRequest(page, size))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(MISSING_PARAMETER_MESSAGE.formatted(missingParam)));

        verify(restaurantHandler, never()).getRestaurants(anyInt(), anyInt());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1"})
    @WithMockUser(roles = CLIENT)
    void getRestaurantsShouldReturnBadRequestWhenPageIsLessThanOne(String page) throws Exception {
        mockMvc.perform(getRestaurantsRequest(page, "10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(VALIDATION_ERROR_MESSAGE))
                .andExpect(jsonPath("$.errors.page").value(PAGE_MIN_MESSAGE));

        verify(restaurantHandler, never()).getRestaurants(anyInt(), anyInt());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-5"})
    @WithMockUser(roles = CLIENT)
    void getRestaurantsShouldReturnBadRequestWhenSizeIsLessThanOne(String size) throws Exception {
        mockMvc.perform(getRestaurantsRequest("1", size))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.size").value(SIZE_MIN_MESSAGE));

        verify(restaurantHandler, never()).getRestaurants(anyInt(), anyInt());
    }

    @Test
    @WithMockUser(roles = CLIENT)
    void getRestaurantsShouldReturnBadRequestWhenSizeExceedsMaximum() throws Exception {
        mockMvc.perform(getRestaurantsRequest("1", "51"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.size").value(SIZE_MAX_MESSAGE));

        verify(restaurantHandler, never()).getRestaurants(anyInt(), anyInt());
    }

    @Test
    @WithMockUser(roles = CLIENT)
    void getRestaurantsShouldReportBothErrorsWhenPageAndSizeAreInvalid() throws Exception {
        mockMvc.perform(getRestaurantsRequest("0", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.page").value(PAGE_MIN_MESSAGE))
                .andExpect(jsonPath("$.errors.size").value(SIZE_MIN_MESSAGE));
    }

    @Test
    @WithMockUser(roles = CLIENT)
    void getRestaurantsShouldReturnBadRequestWhenSizeIsNotNumeric() throws Exception {
        mockMvc.perform(getRestaurantsRequest("1", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(INVALID_PARAMETER_MESSAGE.formatted(SIZE_PARAM)));

        verify(restaurantHandler, never()).getRestaurants(anyInt(), anyInt());
    }

    // ---------- helpers ----------

    private ResultActions performCreateRestaurant(String body) throws Exception {
        return mockMvc.perform(createRestaurantRequest(body));
    }

    private static MockHttpServletRequestBuilder createRestaurantRequest(String body) {
        return post(CREATE_RESTAURANT_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    private static MockHttpServletRequestBuilder getRestaurantsRequest(String page, String size) {
        MockHttpServletRequestBuilder request = get(RESTAURANTS_URL);
        if (page != null) {
            request.param(PAGE_PARAM, page);
        }
        if (size != null) {
            request.param(SIZE_PARAM, size);
        }
        return request;
    }

}