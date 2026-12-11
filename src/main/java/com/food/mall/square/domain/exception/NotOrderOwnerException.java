package com.food.mall.square.domain.exception;

public class NotOrderOwnerException extends RuntimeException {

    public NotOrderOwnerException(String message) {
        super(message);
    }
}