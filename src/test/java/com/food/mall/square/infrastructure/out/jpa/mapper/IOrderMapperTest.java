package com.food.mall.square.infrastructure.out.jpa.mapper;

import com.food.mall.square.domain.model.OrderDishModel;
import com.food.mall.square.domain.model.OrderModel;
import com.food.mall.square.domain.model.builder.OrderModelTestBuilder;
import com.food.mall.square.infrastructure.out.jpa.entity.OrderDishEntity;
import com.food.mall.square.infrastructure.out.jpa.entity.OrderEntity;
import com.food.mall.square.infrastructure.out.jpa.entity.RestaurantEntity;
import com.food.mall.square.infrastructure.out.jpa.entity.builder.OrderEntityTestBuilder;
import com.food.mall.square.infrastructure.out.jpa.entity.builder.RestaurantEntityTestBuilder;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class IOrderMapperTest {

    private static final Long RESTAURANT_ID = 15L;
    private static final String PIN = "0427";

    private static final IOrderMapper orderMapper = Mappers.getMapper(IOrderMapper.class);

    static {
        ReflectionTestUtils.setField(orderMapper, "iDishMapper", Mappers.getMapper(IDishMapper.class));
    }

    // ---------- Model -> entity ----------

    @Test
    void toEntityShouldMapRestaurantIdToARestaurantReferenceWithOnlyTheId() {
        OrderModel model = OrderModelTestBuilder.anOrder().withRestaurantId(RESTAURANT_ID).build();

        OrderEntity entity = orderMapper.toEntity(model);

        // only the id is needed to write the FK
        assertEquals(RESTAURANT_ID, entity.getRestaurant().getId());
        assertThat(entity.getRestaurant()).hasAllNullFieldsOrPropertiesExcept("id");
    }

    @Test
    void toEntityShouldLeaveRestaurantNullWhenRestaurantIdIsNull() {
        OrderModel model = OrderModelTestBuilder.anOrder().withRestaurantId(null).build();

        assertNull(orderMapper.toEntity(model).getRestaurant());
    }

    @Test
    void toEntityShouldMapOrderFieldsAndDishes() {
        OrderModel model = OrderModelTestBuilder.anOrder().withPin(PIN).build();

        OrderEntity entity = orderMapper.toEntity(model);

        assertThat(entity)
                .extracting(OrderEntity::getId, OrderEntity::getClientId, OrderEntity::getDateTime,
                        OrderEntity::getStatus, OrderEntity::getChefId, OrderEntity::getPin)
                .containsExactly(model.getId(), model.getClientId(), model.getDateTime(),
                        model.getStatus(), model.getChefId(), PIN);
        assertThat(entity.getDishes())
                .extracting(dish -> dish.getDish().getId(), OrderDishEntity::getQuantity)
                .containsExactly(tuple(model.getDishes().getFirst().getDish().getId(),
                        model.getDishes().getFirst().getQuantity()));
    }

    // ---------- Entity -> model ----------

    @Test
    void toModelShouldTakeRestaurantIdFromTheRestaurant() {
        RestaurantEntity restaurant = RestaurantEntityTestBuilder.aRestaurant().withId(RESTAURANT_ID).build();
        OrderEntity entity = OrderEntityTestBuilder.anOrder().withRestaurant(restaurant).build();

        assertEquals(RESTAURANT_ID, orderMapper.toModel(entity).getRestaurantId());
    }

    @Test
    void toModelShouldLeaveRestaurantIdNullWhenRestaurantIsNull() {
        OrderEntity entity = OrderEntityTestBuilder.anOrder().withRestaurant(null).build();

        assertNull(orderMapper.toModel(entity).getRestaurantId());
    }

    @Test
    void toModelShouldMapOrderFieldsAndFullDishes() {
        OrderEntity entity = OrderEntityTestBuilder.anOrder().withPin(PIN).build();

        OrderModel model = orderMapper.toModel(entity);

        assertThat(model)
                .extracting(OrderModel::getId, OrderModel::getClientId, OrderModel::getDateTime,
                        OrderModel::getStatus, OrderModel::getChefId, OrderModel::getPin)
                .containsExactly(entity.getId(), entity.getClientId(), entity.getDateTime(),
                        entity.getStatus(), entity.getChefId(), PIN);
        // the dish keeps its name: the list response shows it
        assertThat(model.getDishes())
                .extracting(OrderDishModel::getId, dish -> dish.getDish().getId(),
                        dish -> dish.getDish().getName(), OrderDishModel::getQuantity)
                .containsExactly(tuple(entity.getDishes().getFirst().getId(),
                        entity.getDishes().getFirst().getDish().getId(),
                        entity.getDishes().getFirst().getDish().getName(),
                        entity.getDishes().getFirst().getQuantity()));
    }

    @Test
    void toModelListShouldMapEveryOrderKeepingTheOrder() {
        List<OrderEntity> entities = List.of(
                OrderEntityTestBuilder.anOrder().withId(1L).build(),
                OrderEntityTestBuilder.anOrder().withId(2L).build());

        assertThat(orderMapper.toModelList(entities))
                .extracting(OrderModel::getId)
                .containsExactly(1L, 2L);
    }

    @Test
    void toModelListShouldReturnEmptyListWhenThereAreNoOrders() {
        assertThat(orderMapper.toModelList(List.of())).isEmpty();
    }

    @Test
    void shouldReturnNullWhenSourceIsNull() {
        assertNull(orderMapper.toEntity(null));
        assertNull(orderMapper.toModel(null));
        assertNull(orderMapper.toModelList(null));
    }
}
