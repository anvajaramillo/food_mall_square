package com.food.mall.square.application.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Plato registrado")
@JsonInclude(JsonInclude.Include.NON_NULL)
public record DishResponseDto(

        @Schema(example = "1")
        Long id,

        @Schema(example = "Bandeja paisa")
        String name,

        @Schema(example = "Frijoles, arroz, chicharrón, carne molida, huevo, aguacate y arepa")
        String description,

        @Schema(example = "32000")
        Integer price,

        @Schema(example = "https://mi-cdn.com/platos/bandeja-paisa.png")
        String urlImage,

        @Schema(example = "true")
        Boolean active,

        @Schema(example = "PLATOS_FUERTES")
        String categoryName,

        @Schema(example = "900123456")
        String restaurantNit,

        @Schema(example = "Sabor Paisa")
        String restaurantName
) {}