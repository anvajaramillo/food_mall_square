package com.food.mall.square.infrastructure.out.jpa.entity.builder;

import com.food.mall.square.infrastructure.out.jpa.entity.CategoryEntity;
import com.food.mall.square.infrastructure.out.jpa.entity.DishEntity;
import com.food.mall.square.infrastructure.out.jpa.entity.RestaurantEntity;

public class DishEntityTestBuilder {

    private Long id = 1L;
    private String name = "Bandeja paisa";
    private String description = "Frijoles, arroz, chicharrón, carne molida, huevo, aguacate y arepa";
    private Integer price = 32000;
    private String urlImage = "https://mi-cdn.com/platos/bandeja-paisa.png";
    private Boolean active = true;
    private CategoryEntity category = CategoryEntityTestBuilder.aCategory().build();
    private RestaurantEntity restaurant = RestaurantEntityTestBuilder.aRestaurant().build();

    private DishEntityTestBuilder() {
    }

    public static DishEntityTestBuilder aDish() {
        return new DishEntityTestBuilder();
    }

    // Dish not yet persisted (no id), useful for save() tests
    public static DishEntityTestBuilder aNewDish() {
        return aDish()
                .withId(null);
    }

    public DishEntityTestBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    public DishEntityTestBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public DishEntityTestBuilder withDescription(String description) {
        this.description = description;
        return this;
    }

    public DishEntityTestBuilder withPrice(Integer price) {
        this.price = price;
        return this;
    }

    public DishEntityTestBuilder withUrlImage(String urlImage) {
        this.urlImage = urlImage;
        return this;
    }

    public DishEntityTestBuilder withActive(Boolean active) {
        this.active = active;
        return this;
    }

    public DishEntityTestBuilder withCategory(CategoryEntity category) {
        this.category = category;
        return this;
    }

    public DishEntityTestBuilder withRestaurant(RestaurantEntity restaurant) {
        this.restaurant = restaurant;
        return this;
    }

    public DishEntity build() {
        return DishEntity.builder()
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