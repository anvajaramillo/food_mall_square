package com.food.mall.square.application.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Schema(description = "Plato del pedido y cantidad")
public record OrderDishRequestDto(

        @Schema(example = "1")
        @NotNull(message = "El id del plato es obligatorio")
        @Positive(message = "El id del plato debe ser mayor a 0")
        Long dishId,

        @Schema(example = "2")
        @NotNull(message = "La cantidad es obligatoria")
        @Positive(message = "La cantidad debe ser mayor a 0")
        Integer quantity
) {}