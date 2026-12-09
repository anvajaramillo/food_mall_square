package com.food.mall.square.application.mapper;

import com.food.mall.square.application.dto.builder.request.OrderRequestDtoTestBuilder;
import com.food.mall.square.application.dto.builder.response.OrderResponseDtoTestBuilder;
import com.food.mall.square.application.dto.request.OrderDishRequestDto;
import com.food.mall.square.application.dto.request.OrderRequestDto;
import com.food.mall.square.application.dto.response.OrderDishResponseDto;
import com.food.mall.square.application.dto.response.OrderResponseDto;
import com.food.mall.square.domain.model.DishModel;
import com.food.mall.square.domain.model.OrderDishModel;
import com.food.mall.square.domain.model.OrderModel;
import com.food.mall.square.domain.model.OrderStatus;
import com.food.mall.square.domain.model.builder.OrderDishModelTestBuilder;
import com.food.mall.square.domain.model.builder.OrderModelTestBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mapstruct.factory.Mappers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class IOrderDtoMapperTest {

    // Real MapStruct implementation: stateless, so it can be shared
    private static final IOrderDtoMapper mapper = Mappers.getMapper(IOrderDtoMapper.class);

    // ---------- Request -> model ----------

    @Test
    void toModelShouldMapOnlyRestaurantIdAndRequestedDishes() {
        // client, date and status are filled later by the use case
        OrderModel expected = OrderModelTestBuilder.aRequestedOrder().build();

        OrderModel result = mapper.toModel(OrderRequestDtoTestBuilder.anOrderRequest().build());

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void toModelShouldKeepEveryDishWithItsQuantityInOrder() {
        OrderRequestDto request = OrderRequestDtoTestBuilder.anOrderRequest()
                .withDishes(List.of(
                        new OrderDishRequestDto(1L, 2),
                        new OrderDishRequestDto(5L, 1)))
                .build();

        OrderModel result = mapper.toModel(request);

        assertThat(result.getDishes())
                .extracting(orderDish -> orderDish.getDish().getId(), OrderDishModel::getQuantity)
                .containsExactly(
                        tuple(1L, 2),
                        tuple(5L, 1));
    }

    // ---------- Model -> response ----------

    @Test
    void toResponseShouldMapRestaurantIdStatusKeyAndDishes() {
        OrderResponseDto expected = OrderResponseDtoTestBuilder.anOrderResponse().build();

        OrderResponseDto result = mapper.toResponse(OrderModelTestBuilder.anOrder().build());

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @ParameterizedTest
    @EnumSource(OrderStatus.class)
    void toResponseShouldReturnTheSpanishKeyOfTheStatus(OrderStatus status) {
        OrderModel order = OrderModelTestBuilder.anOrder().withStatus(status).build();

        OrderResponseDto result = mapper.toResponse(order);

        assertThat(result.status()).isEqualTo(status.getKey());
    }

    @Test
    void toResponseShouldMapEveryDishByItsId() {
        // after creating the order each line only carries the dish id
        OrderModel order = OrderModelTestBuilder.anOrder()
                .withDishes(List.of(
                        OrderDishModelTestBuilder.anOrderDish().build(),
                        OrderDishModelTestBuilder.anOrderDish()
                                .withDish(DishModel.builder().id(5L).build())
                                .withQuantity(1)
                                .build()))
                .build();

        OrderResponseDto result = mapper.toResponse(order);

        assertThat(result.dishes()).containsExactly(
                new OrderDishResponseDto(1L, 2),
                new OrderDishResponseDto(5L, 1));
    }

    @Test
    void toResponseShouldReturnNullWhenOrderIsNull() {
        // cast needed: toResponse is overloaded for the order and for its lines
        assertThat(mapper.toResponse((OrderModel) null)).isNull();
    }
}