package com.food.mall.square.application.dto.builder.response;

import com.food.mall.square.application.dto.response.DishResponseDto;

public class DishResponseDtoTestBuilder {

    private Long id = 1L;
    private String name = "Bandeja paisa";
    private String description = "Frijoles, arroz, chicharrón, carne molida, huevo, aguacate y arepa";
    private Integer price = 32000;
    private String urlImage = "https://mi-cdn.com/platos/bandeja-paisa.png";
    private Boolean active = true;
    private String categoryName = "PLATOS_FUERTES";
    private String restaurantNit = "900123456";
    private String restaurantName = "Sabor Paisa";

    private DishResponseDtoTestBuilder() {
    }

    public static DishResponseDtoTestBuilder aDishResponse() {
        return new DishResponseDtoTestBuilder();
    }

    public static DishResponseDtoTestBuilder aMenuDishResponse() {
        return aDishResponse()
                .withId(null)
                .withActive(null)
                .withRestaurantNit(null)
                .withRestaurantName(null);
    }

    public DishResponseDtoTestBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    public DishResponseDtoTestBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public DishResponseDtoTestBuilder withDescription(String description) {
        this.description = description;
        return this;
    }

    public DishResponseDtoTestBuilder withPrice(Integer price) {
        this.price = price;
        return this;
    }

    public DishResponseDtoTestBuilder withUrlImage(String urlImage) {
        this.urlImage = urlImage;
        return this;
    }

    public DishResponseDtoTestBuilder withActive(Boolean active) {
        this.active = active;
        return this;
    }

    public DishResponseDtoTestBuilder withCategoryName(String categoryName) {
        this.categoryName = categoryName;
        return this;
    }

    public DishResponseDtoTestBuilder withRestaurantNit(String restaurantNit) {
        this.restaurantNit = restaurantNit;
        return this;
    }

    public DishResponseDtoTestBuilder withRestaurantName(String restaurantName) {
        this.restaurantName = restaurantName;
        return this;
    }

    public DishResponseDto build() {
        return new DishResponseDto(
                id,
                name,
                description,
                price,
                urlImage,
                active,
                categoryName,
                restaurantNit,
                restaurantName
        );
    }
}