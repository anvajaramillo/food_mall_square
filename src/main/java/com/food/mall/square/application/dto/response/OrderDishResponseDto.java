package com.food.mall.square.application.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Plato del pedido")
public record OrderDishResponseDto(

        @Schema(example = "1")
        Long dishId,

        @Schema(example = "Bandeja paisa")
        String dishName,

        @Schema(example = "2")
        Integer quantity
) {}