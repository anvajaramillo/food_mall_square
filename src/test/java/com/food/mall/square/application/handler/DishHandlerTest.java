package com.food.mall.square.application.handler;

import com.food.mall.square.application.dto.builder.DishRequestDtoTestBuilder;
import com.food.mall.square.application.dto.builder.DishResponseDtoTestBuilder;
import com.food.mall.square.application.dto.request.DishRequestDto;
import com.food.mall.square.application.dto.response.DishResponseDto;
import com.food.mall.square.application.handler.impl.DishHandler;
import com.food.mall.square.application.mapper.IDishDtoMapper;
import com.food.mall.square.domain.api.IDishServicePort;
import com.food.mall.square.domain.model.DishModel;
import com.food.mall.square.domain.model.builder.DishModelTestBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DishHandlerTest {

    @Mock
    private IDishServicePort dishService;
    @Mock
    private IDishDtoMapper dishDtoMapper;
    @InjectMocks
    private DishHandler dishHandler;

    private static final DishRequestDto request = DishRequestDtoTestBuilder.aDishRequest().build();
    private static final DishModel dishToCreate = DishModelTestBuilder.aNewDish().build();
    private static final DishModel createdDish = DishModelTestBuilder.aDish().build();
    private static final DishResponseDto response = DishResponseDtoTestBuilder.aDishResponse().build();

    @Test
    void createDishShouldMapRequestCallServiceAndReturnResponse() {
        when(dishDtoMapper.toModel(request)).thenReturn(dishToCreate);
        when(dishService.createDish(dishToCreate)).thenReturn(createdDish);
        when(dishDtoMapper.toResponse(createdDish)).thenReturn(response);

        DishResponseDto result = dishHandler.createDish(request);

        assertSame(response, result);

        // Verifies the flow: request -> model -> service -> response
        InOrder order = inOrder(dishDtoMapper, dishService);
        order.verify(dishDtoMapper).toModel(request);
        order.verify(dishService).createDish(dishToCreate);
        order.verify(dishDtoMapper).toResponse(createdDish);
    }

    @Test
    void createDishShouldPropagateExceptionAndNotMapResponse() {
        RuntimeException notFound = new RuntimeException("restaurant not found");
        when(dishDtoMapper.toModel(request)).thenReturn(dishToCreate);
        when(dishService.createDish(dishToCreate)).thenThrow(notFound);

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> dishHandler.createDish(request));

        assertSame(notFound, thrown);
        verify(dishDtoMapper, never()).toResponse(any());
    }
}