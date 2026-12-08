package com.food.mall.square.infrastructure.input.rest;

import com.food.mall.square.application.dto.request.DishRequestDto;
import com.food.mall.square.application.dto.request.DishStatusRequestDto;
import com.food.mall.square.application.dto.request.DishUpdateRequestDto;
import com.food.mall.square.application.dto.response.DishResponseDto;
import com.food.mall.square.application.handler.IDishHandler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dishes")
@AllArgsConstructor
@Tag(name = "Platos", description = "Gestión de los platos del menú de cada restaurante")
public class DishRestController {

    private final IDishHandler dishHandler;

    @Operation(summary = "Crear plato",
            description = "Crea un plato activo asociado a un restaurante (por NIT) y a una categoría (por nombre).")
    @ApiResponse(responseCode = "201", description = "Plato creado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "401", description = "Falta el token o no es válido")
    @ApiResponse(responseCode = "403", description = "El usuario no es propietario o no es el dueño del restaurante")
    @ApiResponse(responseCode = "404", description = "El restaurante o la categoría no existen")
    @PreAuthorize("hasRole('OWNER')")
    @PostMapping
    public ResponseEntity<DishResponseDto> createDish(@Valid @RequestBody DishRequestDto dishRequestDto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(dishHandler.createDish(dishRequestDto));
    }

    @Operation(summary = "Modificar plato",
            description = "Actualiza solo el precio y/o la descripción del plato. Los campos que no se envíen no cambian.")
    @ApiResponse(responseCode = "200", description = "Plato actualizado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos, id con formato incorrecto o no se envió ningún campo")
    @ApiResponse(responseCode = "401", description = "Falta el token o no es válido")
    @ApiResponse(responseCode = "403", description = "El usuario no es propietario o no es el dueño del restaurante")
    @ApiResponse(responseCode = "404", description = "El plato no existe")
    @PreAuthorize("hasRole('OWNER')")
    @PatchMapping("/{id}")
    public ResponseEntity<DishResponseDto> updateDish(@PathVariable Long id,
                                                      @Valid @RequestBody DishUpdateRequestDto dishUpdateRequestDto) {
        return ResponseEntity.ok(dishHandler.updateDish(id, dishUpdateRequestDto));
    }

    @Operation(summary = "Habilitar o deshabilitar plato",
            description = "Cambia el estado del plato en el menú. Solo el propietario del restaurante del plato puede hacerlo.")
    @ApiResponse(responseCode = "200", description = "Estado del plato actualizado")
    @ApiResponse(responseCode = "400", description = "Estado ausente o inválido, o id con formato incorrecto")
    @ApiResponse(responseCode = "401", description = "Falta el token o no es válido")
    @ApiResponse(responseCode = "403", description = "El usuario no es propietario o no es el dueño del restaurante")
    @ApiResponse(responseCode = "404", description = "El plato no existe")
    @PreAuthorize("hasRole('OWNER')")
    @PatchMapping("/{id}/status")
    public ResponseEntity<DishResponseDto> changeDishStatus(@PathVariable Long id,
                                                            @Valid @RequestBody DishStatusRequestDto dishStatusRequestDto) {
        return ResponseEntity.ok(dishHandler.changeDishStatus(id, dishStatusRequestDto));
    }
}