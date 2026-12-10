package com.food.mall.square.domain.exception;

public class NoRestaurantEmployeeException extends RuntimeException {

    public NoRestaurantEmployeeException(String message) {
        super(message);
    }
}