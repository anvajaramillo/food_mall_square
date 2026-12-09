package com.food.mall.square.domain.exception;

public class OrderInProgressException extends RuntimeException {

    public OrderInProgressException(String message) {
        super(message);
    }
}