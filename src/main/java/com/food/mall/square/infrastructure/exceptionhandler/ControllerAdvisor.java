package com.food.mall.square.infrastructure.exceptionhandler;

import com.food.mall.square.domain.exception.DishNotFoundInRestaurantException;
import com.food.mall.square.domain.exception.InvalidOrderStatusTransitionException;
import com.food.mall.square.domain.exception.InvalidPinException;
import com.food.mall.square.domain.exception.InvalidRoleException;
import com.food.mall.square.domain.exception.InvalidUserException;
import com.food.mall.square.domain.exception.NoRestaurantEmployeeException;
import com.food.mall.square.domain.exception.NotOrderOwnerException;
import com.food.mall.square.domain.exception.NotRestaurantOwnerException;
import com.food.mall.square.domain.exception.OrderInProgressException;
import com.food.mall.square.infrastructure.out.jpa.exception.CategoryNotFoundException;
import com.food.mall.square.infrastructure.out.jpa.exception.DishNotFoundException;
import com.food.mall.square.infrastructure.out.jpa.exception.OrderNotFoundException;
import com.food.mall.square.infrastructure.out.jpa.exception.RestaurantNotFoundException;
import com.food.mall.square.infrastructure.out.webclient.exception.NotificationDeliveryException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class ControllerAdvisor {

    private static final String VALIDATION_ERROR_MESSAGE = "La solicitud tiene datos inválidos";
    private static final String MALFORMED_REQUEST_MESSAGE = "El cuerpo de la solicitud no es válido o tiene un formato incorrecto";
    private static final String DATA_CONFLICT_MESSAGE = "Ya existe un registro con esos datos";
    private static final String USERS_SERVICE_UNAVAILABLE_MESSAGE = "El servicio de usuarios no está disponible";
    private static final String INTERNAL_ERROR_MESSAGE = "Ocurrió un error inesperado";
    private static final String INVALID_PARAMETER_MESSAGE = "El parámetro '%s' no tiene un formato válido";
    private static final String FORBIDDEN_MESSAGE = "No tienes permisos para realizar esta acción";
    private static final String MISSING_PARAMETER_MESSAGE = "El parámetro '%s' es obligatorio";

    // 400: Jakarta annotations on the DTO failed (@Valid)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        return build(HttpStatus.BAD_REQUEST, VALIDATION_ERROR_MESSAGE, errors);
    }

    // 400: malformed JSON or wrong type (e.g. ownerId = "abc")
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleMalformedRequest(HttpMessageNotReadableException ex) {
        return build(HttpStatus.BAD_REQUEST, MALFORMED_REQUEST_MESSAGE, Map.of());
    }

    // 400: path variable or query param with wrong type (e.g. /dishes/abc)
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return build(HttpStatus.BAD_REQUEST, INVALID_PARAMETER_MESSAGE.formatted(ex.getName()), Map.of());
    }

    // 404: ownerId does not exist in the users service
    @ExceptionHandler({RestaurantNotFoundException.class,
            CategoryNotFoundException.class,
            InvalidUserException.class,
            DishNotFoundException.class,
            DishNotFoundInRestaurantException.class,
            OrderNotFoundException.class})
    public ResponseEntity<ErrorResponse> resourceNotFound(RuntimeException ex) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), Map.of());
    }

    // 400: user exists but does not have the owner role
    @ExceptionHandler(InvalidRoleException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRole(InvalidRoleException ex) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), Map.of());
    }

    // 403: @PreAuthorize rejected the role (without this it would fall into the generic 500)
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        return build(HttpStatus.FORBIDDEN, FORBIDDEN_MESSAGE, Map.of());
    }

    // 403: the owner tries to create or modify a dish of a restaurant that is not theirs
    // 403: the employee tries to get dishes from another restaurant
    // 403: the client tries to cancel an order that is not theirs
    @ExceptionHandler({NotRestaurantOwnerException.class,
            NoRestaurantEmployeeException.class,
            NotOrderOwnerException.class})
    public ResponseEntity<ErrorResponse> handleNoActionAllowed(RuntimeException ex) {
        return build(HttpStatus.FORBIDDEN, ex.getMessage(), Map.of());
    }

    // 409: UNIQUE constraint violation (e.g. duplicate NIT)
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex) {
        return build(HttpStatus.CONFLICT, DATA_CONFLICT_MESSAGE, Map.of());
    }

    // 503: users service is down, unreachable or timed out
    @ExceptionHandler(WebClientRequestException.class)
    public ResponseEntity<ErrorResponse> handleUsersUnreachable(WebClientRequestException ex) {
        log.error("No se pudo conectar con el servicio de usuarios", ex);
        return build(HttpStatus.SERVICE_UNAVAILABLE, USERS_SERVICE_UNAVAILABLE_MESSAGE, Map.of());
    }

    // 503: users service returned an error other than 404 (404 is handled in the adapter)
    @ExceptionHandler(WebClientResponseException.class)
    public ResponseEntity<ErrorResponse> handleUsersError(WebClientResponseException ex) {
        log.error("El servicio de usuarios respondió {}: {}", ex.getStatusCode(), ex.getResponseBodyAsString());
        return build(HttpStatus.SERVICE_UNAVAILABLE, USERS_SERVICE_UNAVAILABLE_MESSAGE, Map.of());
    }

    // 500: anything else, without exposing internal details to the client
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex) {
        log.error("Error no controlado", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, INTERNAL_ERROR_MESSAGE, Map.of());
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParameter(MissingServletRequestParameterException ex) {
        return build(HttpStatus.BAD_REQUEST, MISSING_PARAMETER_MESSAGE.formatted(ex.getParameterName()), Map.of());
    }

    // 400: constraints on query params or path variables failed (e.g. size = 0)
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleMethodValidation(HandlerMethodValidationException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getParameterValidationResults().forEach(result -> result.getResolvableErrors()
                .forEach(error -> errors.putIfAbsent(
                        result.getMethodParameter().getParameterName(), error.getDefaultMessage())));
        return build(HttpStatus.BAD_REQUEST, VALIDATION_ERROR_MESSAGE, errors);
    }

    // 409: the order's current state does not allow the operation
    // (client with an order in progress, or a status change not allowed by OrderStatus)
    @ExceptionHandler({OrderInProgressException.class, InvalidOrderStatusTransitionException.class})
    public ResponseEntity<ErrorResponse> handleOrderConflict(RuntimeException ex) {
        return build(HttpStatus.CONFLICT, ex.getMessage(), Map.of());
    }

    // 400: business errors whose message goes straight to the client
    // - IllegalArgumentException: unknown order status key (e.g. status=FOO), thrown by OrderStatus.fromKey
    // - InvalidPinException: the PIN typed by the employee does not match the one sent to the client
    @ExceptionHandler({IllegalArgumentException.class, InvalidPinException.class})
    public ResponseEntity<ErrorResponse> handleBadRequest(RuntimeException ex) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), Map.of());
    }

    // 503: the SMS could not be sent (messaging service down, timeout or SNS failure); the order is not marked as ready
    @ExceptionHandler(NotificationDeliveryException.class)
    public ResponseEntity<ErrorResponse> handleNotificationDelivery(NotificationDeliveryException ex) {
        log.error("No se pudo enviar la notificación al cliente", ex);
        return build(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage(), Map.of());
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String message, Map<String, String> errors) {
        return ResponseEntity.status(status)
                .body(ErrorResponse.of(status.value(), message, errors));
    }
}