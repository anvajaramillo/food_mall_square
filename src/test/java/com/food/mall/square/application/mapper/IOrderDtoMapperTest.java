package com.food.mall.square.application.mapper;

import com.food.mall.square.application.dto.builder.request.OrderRequestDtoTestBuilder;
import com.food.mall.square.application.dto.builder.response.OrderResponseDtoTestBuilder;
import com.food.mall.square.application.dto.request.OrderDishRequestDto;
import com.food.mall.square.application.dto.request.OrderRequestDto;
import com.food.mall.square.application.dto.response.OrderDishResponseDto;
import com.food.mall.square.application.dto.response.OrderResponseDto;
import com.food.mall.square.application.dto.response.PageResponseDto;
import com.food.mall.square.domain.model.DishModel;
import com.food.mall.square.domain.model.OrderDishModel;
import com.food.mall.square.domain.model.OrderModel;
import com.food.mall.square.domain.model.OrderStatus;
import com.food.mall.square.domain.model.PageModel;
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
    void toResponseShouldMapAllFieldsStatusKeyAndDishesWithName() {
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
                new OrderDishResponseDto(1L, OrderResponseDtoTestBuilder.DISH_NAME, 2),
                new OrderDishResponseDto(5L, null, 1));
    }

    @Test
    void toResponseShouldReturnNullWhenOrderIsNull() {
        // cast needed: toResponse is overloaded for the order and for its lines
        assertThat(mapper.toResponse((OrderModel) null)).isNull();
    }

    @Test
    void toResponseShouldMapClientAndChef() {
        OrderModel order = OrderModelTestBuilder.anOrder().withClientId(7L).withChefId(4L).build();

        OrderResponseDto result = mapper.toResponse(order);

        assertThat(result)
                .extracting(OrderResponseDto::clientId, OrderResponseDto::chefId)
                .containsExactly(7L, 4L);
    }

    // ---------- List and page ----------

    @Test
    void toResponseListShouldMapEveryOrderKeepingTheOrder() {
        List<OrderModel> orders = List.of(
                OrderModelTestBuilder.anOrder().withId(1L).build(),
                OrderModelTestBuilder.anOrder().withId(2L).withStatus(OrderStatus.READY).build());

        assertThat(mapper.toResponseList(orders))
                .extracting(OrderResponseDto::id, OrderResponseDto::status)
                .containsExactly(
                        tuple(1L, OrderStatus.PENDING.getKey()),
                        tuple(2L, OrderStatus.READY.getKey()));
    }

    @Test
    void toPageResponseShouldCopyPaginationInfoAndMapTheContent() {
        PageModel<OrderModel> page = PageModel.of(List.of(OrderModelTestBuilder.anOrder().build()), 2, 10, true);

        PageResponseDto<OrderResponseDto> result = mapper.toPageResponse(page, mapper::toResponseList);

        assertThat(result)
                .extracting(PageResponseDto::page, PageResponseDto::size, PageResponseDto::numberOfElements,
                        PageResponseDto::first, PageResponseDto::last)
                .containsExactly(2, 10, 1, false, false);
        assertThat(result.content()).usingRecursiveComparison()
                .isEqualTo(List.of(OrderResponseDtoTestBuilder.anOrderResponse().build()));
    }

    @Test
    void toPageResponseShouldReturnEmptyContentWhenPageHasNoOrders() {
        PageModel<OrderModel> page = PageModel.of(List.of(), 100, 10, false);

        PageResponseDto<OrderResponseDto> result = mapper.toPageResponse(page, mapper::toResponseList);

        assertThat(result.content()).isEmpty();
        assertThat(result.last()).isTrue();
    }
}
