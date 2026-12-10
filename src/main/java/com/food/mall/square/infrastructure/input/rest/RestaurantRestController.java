package com.food.mall.square.infrastructure.input.rest;

import com.food.mall.square.application.dto.request.RestaurantRequestDto;
import com.food.mall.square.application.dto.response.PageResponseDto;
import com.food.mall.square.application.dto.response.RestaurantResponseDto;
import com.food.mall.square.application.handler.IRestaurantHandler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/restaurants")
@AllArgsConstructor
@Tag(name = "Restaurantes", description = "Gestión de restaurantes de la plazoleta")
public class RestaurantRestController {

    private static final int MAX_PAGE_SIZE = 50;

    private final IRestaurantHandler restaurantHandler;

    @Operation(summary = "Crear restaurante",
            description = "Crea un restaurante asociado a un usuario con rol propietario.")
    @ApiResponse(responseCode = "201", description = "Restaurante creado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos o el usuario no es propietario")
    @ApiResponse(responseCode = "401", description = "Falta el token o no es válido")
    @ApiResponse(responseCode = "403", description = "El usuario no es administrador")
    @ApiResponse(responseCode = "404", description = "El propietario no existe")
    @ApiResponse(responseCode = "409", description = "Ya existe un restaurante con ese NIT")
    @ApiResponse(responseCode = "503", description = "El servicio de usuarios no está disponible")
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    @PostMapping
    public ResponseEntity<RestaurantResponseDto> createRestaurant(
            @Valid @RequestBody RestaurantRequestDto restaurantRequestDto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(restaurantHandler.createRestaurant(restaurantRequestDto));
    }

    @Operation(summary = "Listar restaurantes",
            description = "Lista los restaurantes en orden alfabético, paginados. page empieza en 1.")
    @ApiResponse(responseCode = "200", description = "Página de restaurantes con su información de paginación (content puede venir vacío)")
    @ApiResponse(responseCode = "400", description = "Falta page o size, o tienen un valor inválido")
    @ApiResponse(responseCode = "401", description = "Falta el token o no es válido")
    @ApiResponse(responseCode = "403", description = "El usuario no es cliente")
    @PreAuthorize("hasRole('CLIENT')")
    @GetMapping
    public ResponseEntity<PageResponseDto<RestaurantResponseDto>> getRestaurants(
            @RequestParam @Min(value = 1, message = "La página debe ser mayor o igual a 1") Integer page,
            @RequestParam @Min(value = 1, message = "El tamaño de página debe ser mayor o igual a 1")
            @Max(value = MAX_PAGE_SIZE, message = "El tamaño de página no puede ser mayor a " + MAX_PAGE_SIZE) Integer size) {
        return ResponseEntity.ok(restaurantHandler.getRestaurants(page, size));
    }
}