package com.food.mall.square.application.handler;

import com.food.mall.square.application.dto.builder.request.DishRequestDtoTestBuilder;
import com.food.mall.square.application.dto.builder.request.DishStatusRequestDtoTestBuilder;
import com.food.mall.square.application.dto.builder.response.DishResponseDtoTestBuilder;
import com.food.mall.square.application.dto.builder.request.DishUpdateRequestDtoTestBuilder;
import com.food.mall.square.application.dto.request.DishRequestDto;
import com.food.mall.square.application.dto.request.DishStatusRequestDto;
import com.food.mall.square.application.dto.request.DishUpdateRequestDto;
import com.food.mall.square.application.dto.response.DishResponseDto;
import com.food.mall.square.application.dto.response.PageResponseDto;
import com.food.mall.square.application.handler.impl.DishHandler;
import com.food.mall.square.application.mapper.IDishDtoMapper;
import com.food.mall.square.domain.api.IDishServicePort;
import com.food.mall.square.domain.model.DishModel;
import com.food.mall.square.domain.model.PageModel;
import com.food.mall.square.domain.model.builder.DishModelTestBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DishHandlerTest {

    private static final Long DISH_ID = 1L;
    private static final Long RESTAURANT_ID = 15L;
    private static final String CATEGORY_NAME = "PLATOS_FUERTES";
    private static final int PAGE = 1;
    private static final int PAGE_SIZE = 10;

    @Mock
    private IDishServicePort dishService;
    @Mock
    private IDishDtoMapper dishDtoMapper;
    @InjectMocks
    private DishHandler dishHandler;

    private static final DishRequestDto createRequest = DishRequestDtoTestBuilder.aDishRequest().build();
    private static final DishUpdateRequestDto updateRequest = DishUpdateRequestDtoTestBuilder.aDishUpdateRequest().build();
    private static final DishModel mappedDish = DishModelTestBuilder.aNewDish().build();
    private static final DishModel resultDish = DishModelTestBuilder.aDish().build();
    private static final DishResponseDto response = DishResponseDtoTestBuilder.aDishResponse().build();
    private static final DishStatusRequestDto statusRequest = DishStatusRequestDtoTestBuilder.aDisableRequest().build();
    private static final List<DishModel> menuDishes = List.of(resultDish);
    private static final List<DishResponseDto> menuResponses =
            List.of(DishResponseDtoTestBuilder.aMenuDishResponse().build());

    @Test
    void createDishShouldMapRequestCallServiceAndReturnResponse() {
        when(dishDtoMapper.toModel(createRequest)).thenReturn(mappedDish);
        when(dishService.createDish(mappedDish)).thenReturn(resultDish);
        when(dishDtoMapper.toResponse(resultDish)).thenReturn(response);

        DishResponseDto result = dishHandler.createDish(createRequest);

        assertSame(response, result);

        // Verifies the flow: request -> model -> service -> response
        InOrder order = inOrder(dishDtoMapper, dishService);
        order.verify(dishDtoMapper).toModel(createRequest);
        order.verify(dishService).createDish(mappedDish);
        order.verify(dishDtoMapper).toResponse(resultDish);
    }

    @Test
    void createDishShouldPropagateExceptionAndNotMapResponse() {
        RuntimeException notFound = new RuntimeException("restaurant not found");
        when(dishDtoMapper.toModel(createRequest)).thenReturn(mappedDish);
        when(dishService.createDish(mappedDish)).thenThrow(notFound);

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> dishHandler.createDish(createRequest));

        assertSame(notFound, thrown);
        verify(dishDtoMapper, never()).toResponse(any());
    }

    @Test
    void updateDishShouldMapRequestCallServiceWithIdAndReturnResponse() {
        when(dishDtoMapper.toModel(updateRequest)).thenReturn(mappedDish);
        when(dishService.updateDish(DISH_ID, mappedDish)).thenReturn(resultDish);
        when(dishDtoMapper.toResponse(resultDish)).thenReturn(response);

        DishResponseDto result = dishHandler.updateDish(DISH_ID, updateRequest);

        assertSame(response, result);

        // Verifies the flow: update request -> partial model -> service(id) -> response
        InOrder order = inOrder(dishDtoMapper, dishService);
        order.verify(dishDtoMapper).toModel(updateRequest);
        order.verify(dishService).updateDish(DISH_ID, mappedDish);
        order.verify(dishDtoMapper).toResponse(resultDish);
        verify(dishService, never()).createDish(any());
    }

    @Test
    void updateDishShouldPropagateExceptionAndNotMapResponse() {
        RuntimeException notFound = new RuntimeException("dish not found");
        when(dishDtoMapper.toModel(updateRequest)).thenReturn(mappedDish);
        when(dishService.updateDish(DISH_ID, mappedDish)).thenThrow(notFound);

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> dishHandler.updateDish(DISH_ID, updateRequest));

        assertSame(notFound, thrown);
        verify(dishDtoMapper, never()).toResponse(any());
    }

    @Test
    void changeDishStatusShouldCallServiceWithIdAndActiveAndReturnResponse() {
        when(dishService.changeDishStatus(DISH_ID, statusRequest.active())).thenReturn(resultDish);
        when(dishDtoMapper.toResponse(resultDish)).thenReturn(response);

        DishResponseDto result = dishHandler.changeDishStatus(DISH_ID, statusRequest);

        assertSame(response, result);

        // Verifies the flow: service(id, active) -> response, without mapping the request
        InOrder order = inOrder(dishService, dishDtoMapper);
        order.verify(dishService).changeDishStatus(DISH_ID, statusRequest.active());
        order.verify(dishDtoMapper).toResponse(resultDish);
        verify(dishService, never()).updateDish(any(), any());
    }

    @Test
    void changeDishStatusShouldPropagateExceptionAndNotMapResponse() {
        RuntimeException notFound = new RuntimeException("dish not found");
        when(dishService.changeDishStatus(DISH_ID, statusRequest.active())).thenThrow(notFound);

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> dishHandler.changeDishStatus(DISH_ID, statusRequest));

        assertSame(notFound, thrown);
        verify(dishDtoMapper, never()).toResponse(any());
    }

    @Test
    void getDishesByRestaurantShouldMapContentWithMenuMappingAndKeepPaginationInfo() {
        PageModel<DishModel> dishesPage = PageModel.of(menuDishes, PAGE, PAGE_SIZE, true);
        when(dishService.getDishesByRestaurant(RESTAURANT_ID, CATEGORY_NAME, PAGE, PAGE_SIZE)).thenReturn(dishesPage);
        // toPageResponse is a default method: the mock must run the real code to copy the pagination info
        when(dishDtoMapper.toPageResponse(any(), any())).thenCallRealMethod();
        when(dishDtoMapper.toMenuResponseList(menuDishes)).thenReturn(menuResponses);

        PageResponseDto<DishResponseDto> result =
                dishHandler.getDishesByRestaurant(RESTAURANT_ID, CATEGORY_NAME, PAGE, PAGE_SIZE);

        assertSame(menuResponses, result.content());
        assertEquals(PAGE, result.page());
        assertEquals(PAGE_SIZE, result.size());
        assertEquals(menuDishes.size(), result.numberOfElements());
        assertTrue(result.first());
        assertFalse(result.last());
        // the menu must never use the full response mapping
        verify(dishDtoMapper, never()).toResponse(any());
    }
}