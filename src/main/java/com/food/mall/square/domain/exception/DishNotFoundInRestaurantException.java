package com.food.mall.square.domain.exception;

public class DishNotFoundInRestaurantException extends RuntimeException {

    public DishNotFoundInRestaurantException(String message) {
        super(message);
    }
}