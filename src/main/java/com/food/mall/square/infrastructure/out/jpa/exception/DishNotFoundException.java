package com.food.mall.square.infrastructure.out.jpa.exception;

public class DishNotFoundException extends RuntimeException {

    public DishNotFoundException(String message) {
        super(message);
    }
}