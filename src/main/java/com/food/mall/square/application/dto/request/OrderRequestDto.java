package com.food.mall.square.application.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

@Schema(description = "Datos para realizar un pedido")
public record OrderRequestDto(

        @Schema(example = "15")
        @NotNull(message = "El restaurante es obligatorio")
        @Positive(message = "El id del restaurante debe ser mayor a 0")
        Long restaurantId,

        // @Valid cascades the validation to every dish of the list
        @NotEmpty(message = "El pedido debe tener al menos un plato")
        List<@Valid @NotNull(message = "El plato no puede ser nulo") OrderDishRequestDto> dishes
) {}