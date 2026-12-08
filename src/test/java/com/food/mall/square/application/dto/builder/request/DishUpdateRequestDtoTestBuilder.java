package com.food.mall.square.application.dto.builder.request;

import com.food.mall.square.application.dto.request.DishUpdateRequestDto;

public class DishUpdateRequestDtoTestBuilder {

    public static final Integer NEW_PRICE = 35000;
    public static final String NEW_DESCRIPTION = "Bandeja paisa tradicional con plátano maduro";

    private Integer price = NEW_PRICE;
    private String description = NEW_DESCRIPTION;

    private DishUpdateRequestDtoTestBuilder() {
    }

    // Updates both fields
    public static DishUpdateRequestDtoTestBuilder aDishUpdateRequest() {
        return new DishUpdateRequestDtoTestBuilder();
    }

    // Updates only the price
    public static DishUpdateRequestDtoTestBuilder aPriceUpdateRequest() {
        return aDishUpdateRequest()
                .withDescription(null);
    }

    // Updates only the description
    public static DishUpdateRequestDtoTestBuilder aDescriptionUpdateRequest() {
        return aDishUpdateRequest()
                .withPrice(null);
    }

    // No fields: must fail the isAnyFieldPresent validation
    public static DishUpdateRequestDtoTestBuilder anEmptyUpdateRequest() {
        return aDishUpdateRequest()
                .withPrice(null)
                .withDescription(null);
    }

    public DishUpdateRequestDtoTestBuilder withPrice(Integer price) {
        this.price = price;
        return this;
    }

    public DishUpdateRequestDtoTestBuilder withDescription(String description) {
        this.description = description;
        return this;
    }

    public DishUpdateRequestDto build() {
        return new DishUpdateRequestDto(price, description);
    }

    // Fields set to null are omitted, as a real PATCH client would do
    public String toJson() {
        StringBuilder json = new StringBuilder("{");
        if (price != null) {
            json.append("\"price\": ").append(price);
        }
        if (description != null) {
            if (price != null) {
                json.append(", ");
            }
            json.append("\"description\": \"").append(description).append("\"");
        }
        return json.append("}").toString();
    }
}