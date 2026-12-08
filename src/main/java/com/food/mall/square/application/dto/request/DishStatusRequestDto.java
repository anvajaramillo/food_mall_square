package com.food.mall.square.application.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Estado del plato en el menú: true lo habilita, false lo deshabilita")
public record DishStatusRequestDto(

        @Schema(example = "false")
        @NotNull(message = "El estado del plato es obligatorio")
        Boolean active
) {
}