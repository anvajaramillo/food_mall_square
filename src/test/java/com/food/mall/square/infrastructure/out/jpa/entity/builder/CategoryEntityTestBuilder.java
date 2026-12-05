package com.food.mall.square.infrastructure.out.jpa.entity.builder;

import com.food.mall.square.infrastructure.out.jpa.entity.CategoryEntity;

public class CategoryEntityTestBuilder {

    private Long id = 2L;
    private String name = "PLATOS_FUERTES";
    private String description = "Platos principales";

    private CategoryEntityTestBuilder() {
    }

    public static CategoryEntityTestBuilder aCategory() {
        return new CategoryEntityTestBuilder();
    }

    public CategoryEntityTestBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    public CategoryEntityTestBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public CategoryEntityTestBuilder withDescription(String description) {
        this.description = description;
        return this;
    }

    public CategoryEntity build() {
        return CategoryEntity.builder()
                .id(id)
                .name(name)
                .description(description)
                .build();
    }
}