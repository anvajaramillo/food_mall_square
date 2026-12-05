package com.food.mall.square.application.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

@Schema(description = "Datos para crear un plato")
public record DishRequestDto(

        @Schema(example = "Bandeja paisa")
        @NotBlank(message = "El nombre es obligatorio")
        String name,

        @Schema(example = "Frijoles, arroz, chicharrón, carne molida, huevo, aguacate y arepa")
        @NotBlank(message = "La descripción es obligatoria")
        String description,

        @Schema(example = "32000")
        @NotNull(message = "El precio es obligatorio")
        @Positive(message = "El precio debe ser un número entero mayor a 0")
        Integer price,

        @Schema(example = "https://mi-cdn.com/platos/bandeja-paisa.png")
        @NotBlank(message = "La URL de la imagen es obligatoria")
        String urlImage,

        @Schema(example = "PLATOS_FUERTES")
        @NotBlank(message = "La categoría es obligatoria")
        String categoryName,

        @Schema(example = "900123456")
        @NotBlank(message = "El NIT del restaurante es obligatorio")
        @Pattern(regexp = "^\\d++$", message = "El NIT del restaurante debe ser únicamente numérico")
        String restaurantNit
) {}