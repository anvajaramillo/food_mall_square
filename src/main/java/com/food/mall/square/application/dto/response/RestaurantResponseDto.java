package com.food.mall.square.application.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Restaurante registrado")
@JsonInclude(JsonInclude.Include.NON_NULL)
public record RestaurantResponseDto(

        @Schema(example = "1")
        Long id,

        @Schema(example = "Sabor Paisa 2")
        String name,

        @Schema(example = "900123456")
        String nit,

        @Schema(example = "Calle 10 # 43-12, Medellín")
        String address,

        @Schema(example = "+573005698325")
        String phoneNumber,

        @Schema(example = "https://mi-cdn.com/logos/sabor-paisa.png")
        String urlLogo,

        @Schema(example = "2")
        Long ownerId
) {}
