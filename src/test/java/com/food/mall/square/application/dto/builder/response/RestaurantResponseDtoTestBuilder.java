package com.food.mall.square.application.dto.builder.response;

import com.food.mall.square.application.dto.response.RestaurantResponseDto;

public class RestaurantResponseDtoTestBuilder {

    private Long id = 1L;
    private String name = "Sabor Paisa";
    private String nit = "900123456";
    private String address = "Calle 10 # 43-12, Medellín";
    private String phoneNumber = "+573005698325";
    private String urlLogo = "https://mi-cdn.com/logos/sabor-paisa.png";
    private Long ownerId = 2L;

    private RestaurantResponseDtoTestBuilder() {
    }

    public static RestaurantResponseDtoTestBuilder aRestaurantSummaryResponse() {
        return aRestaurantResponse()
                .withId(null)
                .withNit(null)
                .withAddress(null)
                .withPhoneNumber(null)
                .withOwnerId(null);
    }

    public static RestaurantResponseDtoTestBuilder aRestaurantResponse() {
        return new RestaurantResponseDtoTestBuilder();
    }

    public RestaurantResponseDtoTestBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    public RestaurantResponseDtoTestBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public RestaurantResponseDtoTestBuilder withNit(String nit) {
        this.nit = nit;
        return this;
    }

    public RestaurantResponseDtoTestBuilder withAddress(String address) {
        this.address = address;
        return this;
    }

    public RestaurantResponseDtoTestBuilder withPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
        return this;
    }

    public RestaurantResponseDtoTestBuilder withUrlLogo(String urlLogo) {
        this.urlLogo = urlLogo;
        return this;
    }

    public RestaurantResponseDtoTestBuilder withOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        return this;
    }

    public RestaurantResponseDto build() {
        return new RestaurantResponseDto(
                id,
                name,
                nit,
                address,
                phoneNumber,
                urlLogo,
                ownerId
        );
    }
}