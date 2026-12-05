package com.food.mall.square.infrastructure.out.webclient.adapter;

import com.food.mall.square.domain.model.UserModel;
import com.food.mall.square.domain.spi.webclient.IUserWebClientPort;
import com.food.mall.square.infrastructure.out.webclient.dto.UserClientResponseDto;
import com.food.mall.square.infrastructure.out.webclient.http.IUserHttpClient;
import com.food.mall.square.infrastructure.out.webclient.mapper.IUserClientMapper;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.Optional;

@Component
@AllArgsConstructor
public class UserHttpClientAdapter implements IUserWebClientPort {

    private final IUserClientMapper userMapper;
    private final IUserHttpClient userClient;

    @Override
    public Optional<UserModel> getUserById(Long id) {
        try {
            UserClientResponseDto userDto = userClient.findUserById(id);
            return Optional.ofNullable(userMapper.toModel(userDto));
        } catch (WebClientResponseException.NotFound ex) {
            return Optional.empty();
        }


    }
}
