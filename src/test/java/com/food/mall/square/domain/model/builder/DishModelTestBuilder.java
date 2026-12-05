package com.food.mall.square.domain.model.builder;

import com.food.mall.square.domain.model.CategoryModel;
import com.food.mall.square.domain.model.DishModel;
import com.food.mall.square.domain.model.RestaurantModel;

public class DishModelTestBuilder {

    private Long id = 1L;
    private String name = "Bandeja paisa";
    private String description = "Frijoles, arroz, chicharrón, carne molida, huevo, aguacate y arepa";
    private Integer price = 32000;
    private String urlImage = "https://mi-cdn.com/platos/bandeja-paisa.png";
    private Boolean active = true;
    private CategoryModel category = CategoryModelTestBuilder.aCategory().build();
    private RestaurantModel restaurant = RestaurantModelTestBuilder.aRestaurant().build();

    private DishModelTestBuilder() {
    }

    // Persisted dish with full category and restaurant
    public static DishModelTestBuilder aDish() {
        return new DishModelTestBuilder();
    }

    // Dish as it reaches the use case: no id, no active flag,
    // category with only the name and restaurant with only the NIT
    public static DishModelTestBuilder aNewDish() {
        return aDish()
                .withId(null)
                .withActive(null)
                .withCategory(CategoryModelTestBuilder.aCategoryReference().build())
                .withRestaurant(RestaurantModel.builder()
                        .nit(RestaurantModelTestBuilder.aRestaurant().build().getNit())
                        .build());
    }

    public DishModelTestBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    public DishModelTestBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public DishModelTestBuilder withDescription(String description) {
        this.description = description;
        return this;
    }

    public DishModelTestBuilder withPrice(Integer price) {
        this.price = price;
        return this;
    }

    public DishModelTestBuilder withUrlImage(String urlImage) {
        this.urlImage = urlImage;
        return this;
    }

    public DishModelTestBuilder withActive(Boolean active) {
        this.active = active;
        return this;
    }

    public DishModelTestBuilder withCategory(CategoryModel category) {
        this.category = category;
        return this;
    }

    public DishModelTestBuilder withRestaurant(RestaurantModel restaurant) {
        this.restaurant = restaurant;
        return this;
    }

    public DishModel build() {
        return DishModel.builder()
                .id(id)
                .name(name)
                .description(description)
                .price(price)
                .urlImage(urlImage)
                .active(active)
                .category(category)
                .restaurant(restaurant)
                .build();
    }
}