package com.food.mall.square.domain.model.builder;

import com.food.mall.square.domain.model.RestaurantModel;

public class RestaurantModelTestBuilder {

    private Long id = 1L;
    private String name = "Sabor Paisa";
    private String nit = "900123456";
    private String address = "Calle 10 # 43-12, Medellín";
    private String phoneNumber = "+573005698325";
    private String urlLogo = "https://mi-cdn.com/logos/sabor-paisa.png";
    private Long ownerId = 2L;

    private RestaurantModelTestBuilder() {
    }

    public static RestaurantModelTestBuilder aRestaurant() {
        return new RestaurantModelTestBuilder();
    }

    // Restaurant coming from the request, before being persisted (no id)
    public static RestaurantModelTestBuilder aNewRestaurant() {
        return aRestaurant()
                .withId(null);
    }

    public RestaurantModelTestBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    public RestaurantModelTestBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public RestaurantModelTestBuilder withNit(String nit) {
        this.nit = nit;
        return this;
    }

    public RestaurantModelTestBuilder withAddress(String address) {
        this.address = address;
        return this;
    }

    public RestaurantModelTestBuilder withPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
        return this;
    }

    public RestaurantModelTestBuilder withUrlLogo(String urlLogo) {
        this.urlLogo = urlLogo;
        return this;
    }

    public RestaurantModelTestBuilder withOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        return this;
    }

    public RestaurantModel build() {
        return RestaurantModel.builder()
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
