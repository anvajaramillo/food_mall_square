package com.food.mall.square.application.dto.builder.request;

import com.food.mall.square.application.dto.request.RestaurantRequestDto;

public class RestaurantRequestDtoTestBuilder {

    private String name = "Sabor Paisa";
    private String nit = "900123456";
    private String address = "Calle 10 # 43-12, Medellín";
    private String phoneNumber = "+573005698325";
    private String urlLogo = "https://mi-cdn.com/logos/sabor-paisa.png";
    private Long ownerId = 2L;

    private RestaurantRequestDtoTestBuilder() {
    }

    public static RestaurantRequestDtoTestBuilder aRestaurantRequest() {
        return new RestaurantRequestDtoTestBuilder();
    }

    public RestaurantRequestDtoTestBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public RestaurantRequestDtoTestBuilder withNit(String nit) {
        this.nit = nit;
        return this;
    }

    public RestaurantRequestDtoTestBuilder withAddress(String address) {
        this.address = address;
        return this;
    }

    public RestaurantRequestDtoTestBuilder withPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
        return this;
    }

    public RestaurantRequestDtoTestBuilder withUrlLogo(String urlLogo) {
        this.urlLogo = urlLogo;
        return this;
    }

    public RestaurantRequestDtoTestBuilder withOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        return this;
    }

    public RestaurantRequestDto build() {
        return new RestaurantRequestDto(
                name,
                nit,
                address,
                phoneNumber,
                urlLogo,
                ownerId
        );
    }

    public String toJson() {
        return """
                {
                  "name": %s,
                  "nit": %s,
                  "address": %s,
                  "phoneNumber": %s,
                  "urlLogo": %s,
                  "ownerId": %s
                }
                """.formatted(
                quote(name), quote(nit), quote(address), quote(phoneNumber), quote(urlLogo),
                ownerId == null ? "null" : ownerId.toString());
    }

    private static String quote(String value) {
        return value == null ? "null" : "\"" + value + "\"";
    }
}