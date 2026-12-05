package com.food.mall.square.infrastructure.out.jpa.entity.builder;

import com.food.mall.square.infrastructure.out.jpa.entity.RestaurantEntity;

public class RestaurantEntityTestBuilder {

    private Long id = 1L;
    private String name = "Sabor Paisa";
    private String nit = "900123456";
    private String address = "Calle 10 # 43-12, Medellín";
    private String phoneNumber = "+573005698325";
    private String urlLogo = "https://mi-cdn.com/logos/sabor-paisa.png";
    private Long ownerId = 2L;

    private RestaurantEntityTestBuilder() {
    }

    public static RestaurantEntityTestBuilder aRestaurant() {
        return new RestaurantEntityTestBuilder();
    }

    // Restaurant not yet persisted (no id), useful for save() tests
    public static RestaurantEntityTestBuilder aNewRestaurant() {
        return aRestaurant()
                .withId(null);
    }

    public RestaurantEntityTestBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    public RestaurantEntityTestBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public RestaurantEntityTestBuilder withNit(String nit) {
        this.nit = nit;
        return this;
    }

    public RestaurantEntityTestBuilder withAddress(String address) {
        this.address = address;
        return this;
    }

    public RestaurantEntityTestBuilder withPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
        return this;
    }

    public RestaurantEntityTestBuilder withUrlLogo(String urlLogo) {
        this.urlLogo = urlLogo;
        return this;
    }

    public RestaurantEntityTestBuilder withOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        return this;
    }

    public RestaurantEntity build() {
        return RestaurantEntity.builder()
                .id(id)
                .name(name)
                .nit(nit)
                .address(address)
                .phoneNumber(phoneNumber)
                .urlLogo(urlLogo)
                .ownerId(ownerId)
                .build();
    }
}
