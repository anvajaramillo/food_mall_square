package com.food.mall.square.domain.spi.security;

public interface IAuthenticatedUserPort {

    // id of the user that sent the request (the "sub" claim of the token)
    Long getAuthenticatedUserId();
}