package com.food.mall.square.application.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Schema(description = "Datos para crear un restaurante")
public record RestaurantRequestDto(

        @Schema(example = "Sabor Paisa 2")
        @NotBlank(message = "El nombre es obligatorio")
        @Pattern(regexp = "^[\\d\\s]*+[^\\d\\s].*+$", message = "El nombre no puede contener solo números")
        String name,

        @Schema(example = "900123456")
        @NotBlank(message = "El NIT es obligatorio")
        @Pattern(regexp = "^\\d+$", message = "El NIT debe ser únicamente numérico")
        String nit,

        @Schema(example = "Calle 10 # 43-12, Medellín")
        @NotBlank(message = "La dirección es obligatoria")
        String address,

        @Schema(example = "+573005698325")
        @NotBlank(message = "El teléfono es obligatorio")
        @Size(max = 13, message = "El teléfono debe tener máximo 13 caracteres")
        @Pattern(regexp = "^\\+?\\d{1,12}$", message = "El teléfono debe tener máximo 13 caracteres: números y un + inicial opcional")
        String phoneNumber,

        @Schema(example = "https://mi-cdn.com/logos/sabor-paisa.png")
        @NotBlank(message = "La URL del logo es obligatoria")
        String urlLogo,

        @Schema(example = "2")
        @NotNull(message = "El id del propietario es obligatorio")
        @Positive(message = "El id del propietario debe ser mayor a 0")
        Long ownerId
) {}
