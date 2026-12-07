package com.food.mall.square.domain.exception;

public class NotRestaurantOwnerException extends RuntimeException {

    public NotRestaurantOwnerException(String message) {
        super(message);
    }
}