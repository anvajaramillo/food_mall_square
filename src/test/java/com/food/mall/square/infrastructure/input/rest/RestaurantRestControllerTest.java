package com.food.mall.square.infrastructure.input.rest;

import com.food.mall.square.application.dto.builder.RestaurantRequestDtoTestBuilder;
import com.food.mall.square.application.dto.builder.RestaurantResponseDtoTestBuilder;
import com.food.mall.square.application.dto.request.RestaurantRequestDto;
import com.food.mall.square.application.dto.response.RestaurantResponseDto;
import com.food.mall.square.application.handler.IRestaurantHandler;
import com.food.mall.square.domain.exception.InvalidRoleException;
import com.food.mall.square.domain.exception.InvalidUserException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.net.ConnectException;
import java.net.URI;
import java.nio.charset.StandardCharsets;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RestaurantRestController.class)
class RestaurantRestControllerTest {

    private static final String CREATE_RESTAURANT_URL = "/api/v1/restaurants";

    private static final String VALIDATION_ERROR_MESSAGE = "La solicitud tiene datos inválidos";
    private static final String MALFORMED_REQUEST_MESSAGE = "El cuerpo de la solicitud no es válido o tiene un formato incorrecto";
    private static final String DATA_CONFLICT_MESSAGE = "Ya existe un registro con esos datos";
    private static final String USERS_SERVICE_UNAVAILABLE_MESSAGE = "El servicio de usuarios no está disponible";
    private static final String INTERNAL_ERROR_MESSAGE = "Ocurrió un error inesperado";
    private static final String INVALID_USER_MESSAGE = "el propietario id no es valido o no existe";
    private static final String INVALID_ROLE_MESSAGE = "rol invalido para asignar un restaurante, debe ser propietario";

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private IRestaurantHandler restaurantHandler;

    @Test
    void createRestaurantShouldReturnCreated() throws Exception {
        RestaurantResponseDto response = RestaurantResponseDtoTestBuilder.aRestaurantResponse().build();
        when(restaurantHandler.createRestaurant(any(RestaurantRequestDto.class))).thenReturn(response);

        performCreateRestaurant(RestaurantRequestDtoTestBuilder.aRestaurantRequest().toJson())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(response.id()))
                .andExpect(jsonPath("$.name").value(response.name()))
                .andExpect(jsonPath("$.nit").value(response.nit()))
                .andExpect(jsonPath("$.address").value(response.address()))
                .andExpect(jsonPath("$.phoneNumber").value(response.phoneNumber()))
                .andExpect(jsonPath("$.urlLogo").value(response.urlLogo()))
                .andExpect(jsonPath("$.ownerId").value(response.ownerId()));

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
        String body = RestaurantRequestDtoTestBuilder.aRestaurantRequest().toJson()
                .replace("\"ownerId\": 2", "\"ownerId\": \"abc\"");

        performCreateRestaurant(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(MALFORMED_REQUEST_MESSAGE));

        verify(restaurantHandler, never()).createRestaurant(any());
    }

    @Test
    void createRestaurantShouldReturnNotFoundWhenOwnerDoesNotExist() throws Exception {
        when(restaurantHandler.createRestaurant(any(RestaurantRequestDto.class)))
                .thenThrow(new InvalidUserException(INVALID_USER_MESSAGE));

        performCreateRestaurant(RestaurantRequestDtoTestBuilder.aRestaurantRequest().toJson())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(INVALID_USER_MESSAGE));
    }

    @Test
    void createRestaurantShouldReturnBadRequestWhenUserIsNotOwner() throws Exception {
        when(restaurantHandler.createRestaurant(any(RestaurantRequestDto.class)))
                .thenThrow(new InvalidRoleException(INVALID_ROLE_MESSAGE));

        performCreateRestaurant(RestaurantRequestDtoTestBuilder.aRestaurantRequest().toJson())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(INVALID_ROLE_MESSAGE));
    }

    @Test
    void createRestaurantShouldReturnConflictWhenNitIsDuplicated() throws Exception {
        when(restaurantHandler.createRestaurant(any(RestaurantRequestDto.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate nit"));

        performCreateRestaurant(RestaurantRequestDtoTestBuilder.aRestaurantRequest().toJson())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(DATA_CONFLICT_MESSAGE));
    }

    @Test
    void createRestaurantShouldReturnServiceUnavailableWhenUsersServiceIsUnreachable() throws Exception {
        WebClientRequestException unreachable = new WebClientRequestException(
                new ConnectException("Connection refused"), HttpMethod.GET,
                URI.create("http://localhost:8081/api/v1/users/2"), new HttpHeaders());
        when(restaurantHandler.createRestaurant(any(RestaurantRequestDto.class))).thenThrow(unreachable);

        performCreateRestaurant(RestaurantRequestDtoTestBuilder.aRestaurantRequest().toJson())
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value(USERS_SERVICE_UNAVAILABLE_MESSAGE));
    }

    @Test
    void createRestaurantShouldReturnServiceUnavailableWhenUsersServiceFails() throws Exception {
        WebClientResponseException serverError = WebClientResponseException.create(
                HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error",
                new HttpHeaders(), new byte[0], StandardCharsets.UTF_8, null);
        when(restaurantHandler.createRestaurant(any(RestaurantRequestDto.class))).thenThrow(serverError);

        performCreateRestaurant(RestaurantRequestDtoTestBuilder.aRestaurantRequest().toJson())
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value(USERS_SERVICE_UNAVAILABLE_MESSAGE));
    }

    @Test
    void createRestaurantShouldReturnInternalServerErrorOnUnexpectedException() throws Exception {
        when(restaurantHandler.createRestaurant(any(RestaurantRequestDto.class)))
                .thenThrow(new IllegalStateException("unexpected"));

        performCreateRestaurant(RestaurantRequestDtoTestBuilder.aRestaurantRequest().toJson())
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value(INTERNAL_ERROR_MESSAGE));
    }

    private ResultActions performCreateRestaurant(String body) throws Exception {
        return mockMvc.perform(post(CREATE_RESTAURANT_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }
}