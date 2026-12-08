package com.food.mall.square.application.dto.builder.request;

import com.food.mall.square.application.dto.request.DishRequestDto;

public class DishRequestDtoTestBuilder {

    private String name = "Bandeja paisa";
    private String description = "Frijoles, arroz, chicharrón, carne molida, huevo, aguacate y arepa";
    private Integer price = 32000;
    private String urlImage = "https://mi-cdn.com/platos/bandeja-paisa.png";
    private String categoryName = "PLATOS_FUERTES";
    private String restaurantNit = "900123456";

    private DishRequestDtoTestBuilder() {
    }

    public static DishRequestDtoTestBuilder aDishRequest() {
        return new DishRequestDtoTestBuilder();
    }

    public DishRequestDtoTestBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public DishRequestDtoTestBuilder withDescription(String description) {
        this.description = description;
        return this;
    }

    public DishRequestDtoTestBuilder withPrice(Integer price) {
        this.price = price;
        return this;
    }

    public DishRequestDtoTestBuilder withUrlImage(String urlImage) {
        this.urlImage = urlImage;
        return this;
    }

    public DishRequestDtoTestBuilder withCategoryName(String categoryName) {
        this.categoryName = categoryName;
        return this;
    }

    public DishRequestDtoTestBuilder withRestaurantNit(String restaurantNit) {
        this.restaurantNit = restaurantNit;
        return this;
    }

    public DishRequestDto build() {
        return new DishRequestDto(
                name,
                description,
                price,
                urlImage,
                categoryName,
                restaurantNit
        );
    }

    public String toJson() {
        return """
                {
                  "name": %s,
                  "description": %s,
                  "price": %s,
                  "urlImage": %s,
                  "categoryName": %s,
                  "restaurantNit": %s
                }
                """.formatted(
                quote(name), quote(description),
                price == null ? "null" : price.toString(),
                quote(urlImage), quote(categoryName), quote(restaurantNit));
    }

    private static String quote(String value) {
        return value == null ? "null" : "\"" + value + "\"";
    }
}