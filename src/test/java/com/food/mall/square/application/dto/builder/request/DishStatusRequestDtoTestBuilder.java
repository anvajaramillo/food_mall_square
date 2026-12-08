package com.food.mall.square.application.dto.builder.request;

import com.food.mall.square.application.dto.request.DishStatusRequestDto;

public class DishStatusRequestDtoTestBuilder {

    private Boolean active = false;

    private DishStatusRequestDtoTestBuilder() {
    }

    // Disables the dish (default)
    public static DishStatusRequestDtoTestBuilder aDisableRequest() {
        return new DishStatusRequestDtoTestBuilder();
    }

    // Enables the dish
    public static DishStatusRequestDtoTestBuilder anEnableRequest() {
        return aDisableRequest().withActive(true);
    }

    public DishStatusRequestDtoTestBuilder withActive(Boolean active) {
        this.active = active;
        return this;
    }

    public DishStatusRequestDto build() {
        return new DishStatusRequestDto(active);
    }

    // A null field is omitted, as a real PATCH client would do
    public String toJson() {
        return active == null ? "{}" : "{\"active\": " + active + "}";
    }
}