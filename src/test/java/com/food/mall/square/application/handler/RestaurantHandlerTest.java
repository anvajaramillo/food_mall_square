package com.food.mall.square.application.handler;

import com.food.mall.square.application.dto.builder.request.RestaurantRequestDtoTestBuilder;
import com.food.mall.square.application.dto.builder.response.RestaurantResponseDtoTestBuilder;
import com.food.mall.square.application.dto.request.RestaurantRequestDto;
import com.food.mall.square.application.dto.response.PageResponseDto;
import com.food.mall.square.application.dto.response.RestaurantResponseDto;
import com.food.mall.square.application.handler.impl.RestaurantHandler;
import com.food.mall.square.application.mapper.IRestaurantDtoMapper;
import com.food.mall.square.domain.api.IRestaurantServicePort;
import com.food.mall.square.domain.exception.InvalidRoleException;
import com.food.mall.square.domain.model.PageModel;
import com.food.mall.square.domain.model.RestaurantModel;
import com.food.mall.square.domain.model.builder.RestaurantModelTestBuilder;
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
class RestaurantHandlerTest {

    private static final String INVALID_ROLE_MESSAGE = "rol invalido para asignar un restaurante, debe ser propietario";
    private static final int PAGE = 1;
    private static final int PAGE_SIZE = 10;

    @Mock
    private IRestaurantServicePort restaurantService;
    @Mock
    private IRestaurantDtoMapper restaurantDtoMapper;
    @InjectMocks
    private RestaurantHandler restaurantHandler;

    // Static is safe here: the handler only passes these objects through, it never mutates them
    private static final RestaurantRequestDto request = RestaurantRequestDtoTestBuilder.aRestaurantRequest().build();
    private static final RestaurantModel restaurantToCreate = RestaurantModelTestBuilder.aNewRestaurant().build();
    private static final RestaurantModel createdRestaurant = RestaurantModelTestBuilder.aRestaurant().build();
    private static final RestaurantResponseDto response = RestaurantResponseDtoTestBuilder.aRestaurantResponse().build();
    private static final List<RestaurantModel> restaurants = List.of(createdRestaurant);
    private static final List<RestaurantResponseDto> summaries =
            List.of(RestaurantResponseDtoTestBuilder.aRestaurantSummaryResponse().build());

    @Test
    void createRestaurantShouldMapRequestCallServiceAndReturnResponse() {
        when(restaurantDtoMapper.toModel(request)).thenReturn(restaurantToCreate);
        when(restaurantService.createRestaurant(restaurantToCreate)).thenReturn(createdRestaurant);
        when(restaurantDtoMapper.toResponse(createdRestaurant)).thenReturn(response);

        RestaurantResponseDto result = restaurantHandler.createRestaurant(request);

        assertSame(response, result);

        // Verifies the flow: request -> model -> service -> response
        InOrder order = inOrder(restaurantDtoMapper, restaurantService);
        order.verify(restaurantDtoMapper).toModel(request);
        order.verify(restaurantService).createRestaurant(restaurantToCreate);
        order.verify(restaurantDtoMapper).toResponse(createdRestaurant);
    }

    @Test
    void createRestaurantShouldPropagateDomainExceptionAndNotMapResponse() {
        InvalidRoleException domainError = new InvalidRoleException(INVALID_ROLE_MESSAGE);
        when(restaurantDtoMapper.toModel(request)).thenReturn(restaurantToCreate);
        when(restaurantService.createRestaurant(restaurantToCreate)).thenThrow(domainError);

        InvalidRoleException thrown = assertThrows(InvalidRoleException.class,
                () -> restaurantHandler.createRestaurant(request));

        assertSame(domainError, thrown);
        verify(restaurantDtoMapper, never()).toResponse(any());
    }

    @Test
    void getRestaurantsShouldMapContentWithSummaryMappingAndKeepPaginationInfo() {
        PageModel<RestaurantModel> restaurantsPage = PageModel.of(restaurants, PAGE, PAGE_SIZE, true);
        when(restaurantService.getRestaurants(PAGE, PAGE_SIZE)).thenReturn(restaurantsPage);
        // toPageResponse is a default method: the mock must run the real code to copy the pagination info
        when(restaurantDtoMapper.toPageResponse(any(), any())).thenCallRealMethod();
        when(restaurantDtoMapper.toSummaryResponseList(restaurants)).thenReturn(summaries);

        PageResponseDto<RestaurantResponseDto> result = restaurantHandler.getRestaurants(PAGE, PAGE_SIZE);

        assertSame(summaries, result.content());
        assertEquals(PAGE, result.page());
        assertEquals(PAGE_SIZE, result.size());
        assertEquals(restaurants.size(), result.numberOfElements());
        assertTrue(result.first());
        assertFalse(result.last());
        // the list must never use the full response mapping
        verify(restaurantDtoMapper, never()).toResponse(any());
    }
}