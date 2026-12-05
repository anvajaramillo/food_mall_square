package com.food.mall.square.domain.spi.webclient;

import com.food.mall.square.domain.model.UserModel;

import java.util.Optional;

public interface IUserWebClientPort {

    Optional<UserModel> getUserById(Long id);
}
