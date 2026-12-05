package com.food.mall.square.infrastructure.out.webclient.adapter;

import com.food.mall.square.domain.model.UserModel;
import com.food.mall.square.domain.model.builder.UserModelTestBuilder;
import com.food.mall.square.infrastructure.out.webclient.dto.UserClientResponseDto;
import com.food.mall.square.infrastructure.out.webclient.dto.builder.UserClientResponseDtoTestBuilder;
import com.food.mall.square.infrastructure.out.webclient.http.IUserHttpClient;
import com.food.mall.square.infrastructure.out.webclient.mapper.IUserClientMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserHttpClientAdapterTest {

    private static final Long USER_ID = 2L;
    private static final Long NON_EXISTENT_ID = 999L;

    @Mock
    private IUserClientMapper userMapper;
    @Mock
    private IUserHttpClient userClient;
    @InjectMocks
    private UserHttpClientAdapter userHttpClientAdapter;

    private static final UserClientResponseDto userDto = UserClientResponseDtoTestBuilder.anOwner().build();
    private static final UserModel userModel = UserModelTestBuilder.anOwner().build();

    @Test
    void getUserByIdShouldReturnMappedModelWhenUserExists() {
        when(userClient.findUserById(USER_ID)).thenReturn(userDto);
        when(userMapper.toModel(userDto)).thenReturn(userModel);

        Optional<UserModel> result = userHttpClientAdapter.getUserById(USER_ID);

        assertTrue(result.isPresent());
        assertSame(userModel, result.get());
        verify(userClient).findUserById(USER_ID);
        verify(userMapper).toModel(userDto);
    }

    @Test
    void getUserByIdShouldReturnEmptyWhenUsersServiceRespondsNotFound() {
        when(userClient.findUserById(NON_EXISTENT_ID)).thenThrow(buildException(HttpStatus.NOT_FOUND));

        Optional<UserModel> result = userHttpClientAdapter.getUserById(NON_EXISTENT_ID);

        assertTrue(result.isEmpty());
        verify(userMapper, never()).toModel(any());
    }

    @Test
    void getUserByIdShouldReturnEmptyWhenUsersServiceReturnsNoBody() {
        when(userClient.findUserById(USER_ID)).thenReturn(null);

        Optional<UserModel> result = userHttpClientAdapter.getUserById(USER_ID);

        assertTrue(result.isEmpty());
    }

    @Test
    void getUserByIdShouldPropagateExceptionWhenUsersServiceFails() {
        WebClientResponseException serverError = buildException(HttpStatus.INTERNAL_SERVER_ERROR);
        when(userClient.findUserById(USER_ID)).thenThrow(serverError);

        WebClientResponseException thrown = assertThrows(WebClientResponseException.class,
                () -> userHttpClientAdapter.getUserById(USER_ID));

        assertSame(serverError, thrown);
        verify(userMapper, never()).toModel(any());
    }

    // Builds the same exception WebClient throws for the given HTTP status (e.g. 404 -> NotFound subclass)
    private static WebClientResponseException buildException(HttpStatus status) {
        return WebClientResponseException.create(
                status, status.getReasonPhrase(), new HttpHeaders(), new byte[0], StandardCharsets.UTF_8, null);
    }
}