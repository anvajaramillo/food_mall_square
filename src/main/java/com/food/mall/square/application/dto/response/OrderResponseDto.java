package com.food.mall.square.application.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "Pedido registrado")
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OrderResponseDto(

        @Schema(example = "1")
        Long id,

        @Schema(example = "15")
        Long restaurantId,

        @Schema(example = "7")
        Long clientId,

        @Schema(example = "4")
        Long chefId,

        @Schema(example = "PENDIENTE")
        String status,

        @Schema(example = "2026-12-09T13:00:00")
        LocalDateTime dateTime,

        List<OrderDishResponseDto> dishes
) {}