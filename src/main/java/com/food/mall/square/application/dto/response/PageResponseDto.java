package com.food.mall.square.application.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Página de resultados con su información de paginación")
public record PageResponseDto<T>(

        List<T> content,

        @Schema(example = "1")
        int page,

        @Schema(example = "10")
        int size,

        @Schema(example = "10")
        int numberOfElements,

        @Schema(example = "true")
        boolean first,

        @Schema(example = "false")
        boolean last
) {}