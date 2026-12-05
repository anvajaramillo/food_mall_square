package com.food.mall.square.domain.model.builder;

import com.food.mall.square.domain.model.CategoryModel;

public class CategoryModelTestBuilder {

    private Long id = 2L;
    private String name = "PLATOS_FUERTES";
    private String description = "Platos principales";

    private CategoryModelTestBuilder() {
    }

    public static CategoryModelTestBuilder aCategory() {
        return new CategoryModelTestBuilder();
    }

    // Category as it comes from the request: only the name, as built by IDishDtoMapper
    public static CategoryModelTestBuilder aCategoryReference() {
        return aCategory()
                .withId(null)
                .withDescription(null);
    }

    public CategoryModelTestBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    public CategoryModelTestBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public CategoryModelTestBuilder withDescription(String description) {
        this.description = description;
        return this;
    }

    public CategoryModel build() {
        return CategoryModel.builder()
                .id(id)
                .name(name)
                .description(description)
                .build();
    }
}