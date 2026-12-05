package com.food.mall.square.application.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

@Schema(description = "Campos modificables de un plato. Solo se actualizan los que se envíen")
public record DishUpdateRequestDto(

        @Schema(example = "35000")
        @Positive(message = "El precio debe ser un número entero mayor a 0")
        Integer price,

        @Schema(example = "Frijoles, arroz, chicharrón, carne en polvo, huevo, plátano, aguacate y arepa")
        @Pattern(regexp = "^\\s*+\\S.*+$", message = "La descripción no puede estar vacía")
        String description
) {

    // Fails when the body has neither price nor description
    @Schema(hidden = true)
    @AssertTrue(message = "Debe enviar al menos el precio o la descripción")
    public boolean isAnyFieldPresent() {
        return price != null || description != null;
    }
}