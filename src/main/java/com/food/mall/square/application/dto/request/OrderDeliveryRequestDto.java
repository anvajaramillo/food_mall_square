package com.food.mall.square.application.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@Schema(description = "PIN de seguridad que el cliente recibió por SMS para reclamar su pedido")
public record OrderDeliveryRequestDto(

        @Schema(example = "0427")
        @NotBlank(message = "El PIN es obligatorio")
        @Pattern(regexp = "\\d{4}", message = "El PIN debe tener 4 dígitos")
        String pin
) {
}