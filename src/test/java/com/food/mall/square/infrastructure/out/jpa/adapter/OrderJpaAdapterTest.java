package com.food.mall.square.infrastructure.out.jpa.adapter;

import com.food.mall.square.domain.model.OrderModel;
import com.food.mall.square.domain.model.OrderStatus;
import com.food.mall.square.domain.model.PageModel;
import com.food.mall.square.domain.model.builder.OrderModelTestBuilder;
import com.food.mall.square.infrastructure.out.jpa.entity.OrderEntity;
import com.food.mall.square.infrastructure.out.jpa.entity.builder.OrderEntityTestBuilder;
import com.food.mall.square.infrastructure.out.jpa.exception.OrderNotFoundException;
import com.food.mall.square.infrastructure.out.jpa.mapper.IOrderMapper;
import com.food.mall.square.infrastructure.out.jpa.repository.IOrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SliceImpl;
import org.springframework.data.domain.Sort;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderJpaAdapterTest {

    private static final Long GENERATED_ID = 1L;
    private static final Long CLIENT_ID = 3L;
    private static final Set<OrderStatus> EXPECTED_IN_PROGRESS_STATUSES =
            Set.of(OrderStatus.PENDING, OrderStatus.IN_PREPARATION, OrderStatus.READY);

    private static final Long RESTAURANT_ID = 1L;
    private static final Long NON_EXISTENT_ID = 999L;
    private static final Long CHEF_ID = 4L;

    private static final String ORDER_NOT_FOUND_MESSAGE = "El pedido no existe";
    private static final OrderStatus STATUS = OrderStatus.PENDING;
    private static final int PAGE_SIZE = 10;
    // oldest orders first
    private static final Sort BY_DATE_TIME_ASC = Sort.by(Sort.Order.asc("dateTime"));

    @Mock
    private IOrderRepository orderRepository;
    @Mock
    private IOrderMapper orderMapper;
    @InjectMocks
    private OrderJpaAdapter orderJpaAdapter;

    @Captor
    private ArgumentCaptor<Collection<OrderStatus>> statusesCaptor;
    @Captor
    private ArgumentCaptor<OrderEntity> entityCaptor;

    // Order ready to persist: client, date and status already set by the use case
    private static final OrderModel orderToSave = OrderModelTestBuilder.anOrder().withId(null).build();
    private static final OrderModel savedOrder = OrderModelTestBuilder.anOrder().withId(GENERATED_ID).build();
    private static final OrderEntity entityToSave = OrderEntityTestBuilder.aNewOrder().build();
    private static final OrderEntity savedEntity = OrderEntityTestBuilder.anOrder().withId(GENERATED_ID).build();

    // ---------- Create order ----------

    @Test
    void saveOrderShouldSaveAndReturnMappedModel() {
        when(orderMapper.toEntity(orderToSave)).thenReturn(entityToSave);
        when(orderRepository.save(entityToSave)).thenReturn(savedEntity);
        when(orderMapper.toModel(savedEntity)).thenReturn(savedOrder);

        OrderModel result = orderJpaAdapter.saveOrder(orderToSave);

        assertSame(savedOrder, result);
        assertEquals(GENERATED_ID, result.getId());

        // Verifies the flow: model -> entity -> save (cascades to the lines) -> model
        InOrder order = inOrder(orderMapper, orderRepository);
        order.verify(orderMapper).toEntity(orderToSave);
        order.verify(orderRepository).save(entityCaptor.capture());
        order.verify(orderMapper).toModel(savedEntity);

        // The repository receives the entity built by the mapper, with its values and lines untouched
        OrderEntity persisted = entityCaptor.getValue();
        assertSame(entityToSave, persisted);
        assertNull(persisted.getId());
        assertEquals(orderToSave.getClientId(), persisted.getClientId());
        assertEquals(orderToSave.getStatus(), persisted.getStatus());
        assertEquals(orderToSave.getDishes().size(), persisted.getDishes().size());
        assertThat(persisted).usingRecursiveComparison()
                .isEqualTo(OrderEntityTestBuilder.aNewOrder().build());
    }

    @Test
    void saveOrderShouldPropagateExceptionWhenSaveFails() {
        // e.g. the partial unique index rejects a second order in progress for the same client
        when(orderMapper.toEntity(orderToSave)).thenReturn(entityToSave);
        when(orderRepository.save(entityToSave))
                .thenThrow(new DataIntegrityViolationException("commands_client_in_progress_uk"));

        assertThrows(DataIntegrityViolationException.class,
                () -> orderJpaAdapter.saveOrder(orderToSave));

        verify(orderMapper, never()).toModel(any());
    }

    // ---------- Order in progress ----------

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void existsOrderInProgressByRestaurantIdAndClientIdShouldReturnRepositoryResult(boolean exists) {
        when(orderRepository.existsByRestaurantIdAndClientIdAndStatusIn(eq(RESTAURANT_ID), eq(CLIENT_ID), anyCollection())).thenReturn(exists);

        assertEquals(exists, orderJpaAdapter.existsOrderInProgressByRestaurantIdAndClientId(RESTAURANT_ID, CLIENT_ID));
    }

    @Test
    void existsOrderInProgressByRestaurantIdAndClientIdShouldQueryOnlyNonFinalStatuses() {
        when(orderRepository.existsByRestaurantIdAndClientIdAndStatusIn(eq(RESTAURANT_ID), eq(CLIENT_ID), anyCollection())).thenReturn(false);

        orderJpaAdapter.existsOrderInProgressByRestaurantIdAndClientId(RESTAURANT_ID, CLIENT_ID);

        // PENDING must be included: a just-created order already blocks a new one
        verify(orderRepository).existsByRestaurantIdAndClientIdAndStatusIn(eq(RESTAURANT_ID), eq(CLIENT_ID), statusesCaptor.capture());
        assertEquals(EXPECTED_IN_PROGRESS_STATUSES, Set.copyOf(statusesCaptor.getValue()));
    }

    // ---------- Orders by restaurant and status ----------

    @ParameterizedTest
    @CsvSource({"1, 0", "2, 1", "5, 4"})
    void getOrdersByRestaurantAndStatusShouldRequestZeroBasedPageSortedByDateTime(int apiPage, int springPage) {
        List<OrderEntity> entities = List.of(savedEntity);
        List<OrderModel> models = List.of(savedOrder);
        // PageRequest.equals compares page, size and sort; strict stubs fail on any mismatch
        Pageable expectedPageable = PageRequest.of(springPage, PAGE_SIZE, BY_DATE_TIME_ASC);
        when(orderRepository.findAllByRestaurantIdAndStatus(RESTAURANT_ID, STATUS, expectedPageable))
                .thenReturn(new SliceImpl<>(entities, expectedPageable, false));
        when(orderMapper.toModelList(entities)).thenReturn(models);

        PageModel<OrderModel> result =
                orderJpaAdapter.getOrdersByRestaurantAndStatus(RESTAURANT_ID, STATUS, apiPage, PAGE_SIZE);

        // the page info keeps the 1-based page of the API
        assertEquals(models, result.getContent());
        assertEquals(apiPage, result.getPage());
        assertEquals(PAGE_SIZE, result.getSize());
        assertEquals(models.size(), result.getNumberOfElements());
    }

    @ParameterizedTest
    @CsvSource({"true, false", "false, true"})
    void getOrdersByRestaurantAndStatusShouldMarkLastPageFromSliceHasNext(boolean hasNext, boolean expectedLast) {
        List<OrderEntity> entities = List.of(savedEntity);
        Pageable pageable = PageRequest.of(0, PAGE_SIZE, BY_DATE_TIME_ASC);
        when(orderRepository.findAllByRestaurantIdAndStatus(RESTAURANT_ID, STATUS, pageable))
                .thenReturn(new SliceImpl<>(entities, pageable, hasNext));
        when(orderMapper.toModelList(entities)).thenReturn(List.of(savedOrder));

        PageModel<OrderModel> result =
                orderJpaAdapter.getOrdersByRestaurantAndStatus(RESTAURANT_ID, STATUS, 1, PAGE_SIZE);

        assertTrue(result.isFirst());
        assertEquals(expectedLast, result.isLast());
    }

    @Test
    void getOrdersByRestaurantAndStatusShouldReturnEmptyLastPageWhenPageHasNoData() {
        List<OrderEntity> noEntities = List.of();
        Pageable pageable = PageRequest.of(99, PAGE_SIZE, BY_DATE_TIME_ASC);
        when(orderRepository.findAllByRestaurantIdAndStatus(RESTAURANT_ID, STATUS, pageable))
                .thenReturn(new SliceImpl<>(noEntities, pageable, false));
        when(orderMapper.toModelList(noEntities)).thenReturn(List.of());

        PageModel<OrderModel> result =
                orderJpaAdapter.getOrdersByRestaurantAndStatus(RESTAURANT_ID, STATUS, 100, PAGE_SIZE);

        assertTrue(result.getContent().isEmpty());
        assertEquals(0, result.getNumberOfElements());
        assertFalse(result.isFirst());
        assertTrue(result.isLast());
    }

    // ---------- Order by id ----------

    @Test
    void getOrderByIdShouldReturnMappedModelWhenOrderExists() {
        when(orderRepository.findById(GENERATED_ID)).thenReturn(Optional.of(savedEntity));
        when(orderMapper.toModel(savedEntity)).thenReturn(savedOrder);

        assertSame(savedOrder, orderJpaAdapter.getOrderById(GENERATED_ID));
    }

    @Test
    void getOrderByIdShouldThrowOrderNotFoundExceptionWhenOrderDoesNotExist() {
        when(orderRepository.findById(NON_EXISTENT_ID)).thenReturn(Optional.empty());

        OrderNotFoundException exception = assertThrows(OrderNotFoundException.class,
                () -> orderJpaAdapter.getOrderById(NON_EXISTENT_ID));

        assertEquals(ORDER_NOT_FOUND_MESSAGE, exception.getMessage());
        verify(orderMapper, never()).toModel(any());
    }

    // ---------- Update through saveOrder ----------

    @Test
    void saveOrderShouldUpdateAnExistingOrderWithItsChefAndStatus() {
        // HU13: an order with id is merged with the new chef and status
        OrderModel assignedOrder = OrderModelTestBuilder.anOrder()
                .withChefId(CHEF_ID).withStatus(OrderStatus.IN_PREPARATION).build();
        OrderEntity assignedEntity = OrderEntityTestBuilder.anOrder()
                .withChefId(CHEF_ID).withStatus(OrderStatus.IN_PREPARATION).build();
        when(orderMapper.toEntity(assignedOrder)).thenReturn(assignedEntity);
        when(orderRepository.save(assignedEntity)).thenReturn(assignedEntity);
        when(orderMapper.toModel(assignedEntity)).thenReturn(assignedOrder);

        OrderModel result = orderJpaAdapter.saveOrder(assignedOrder);

        assertSame(assignedOrder, result);

        // The entity sent to the repository keeps its id and carries the chef and the new status
        verify(orderRepository).save(entityCaptor.capture());
        OrderEntity persisted = entityCaptor.getValue();
        assertSame(assignedEntity, persisted);
        assertEquals(GENERATED_ID, persisted.getId());
        assertEquals(CHEF_ID, persisted.getChefId());
        assertEquals(OrderStatus.IN_PREPARATION, persisted.getStatus());
        assertThat(persisted).usingRecursiveComparison()
                .isEqualTo(OrderEntityTestBuilder.anOrder()
                        .withChefId(CHEF_ID).withStatus(OrderStatus.IN_PREPARATION).build());
    }

    @Test
    void saveOrderShouldUpdateAnExistingOrderWithItsPinAndReadyStatus() {
        OrderModel readyOrder = OrderModelTestBuilder.anOrder()
                .withChefId(CHEF_ID).withStatus(OrderStatus.READY).withPin(OrderModelTestBuilder.PIN).build();
        OrderEntity readyEntity = OrderEntityTestBuilder.anOrder()
                .withChefId(CHEF_ID).withStatus(OrderStatus.READY).withPin(OrderModelTestBuilder.PIN).build();
        when(orderMapper.toEntity(readyOrder)).thenReturn(readyEntity);
        when(orderRepository.save(readyEntity)).thenReturn(readyEntity);
        when(orderMapper.toModel(readyEntity)).thenReturn(readyOrder);

        OrderModel result = orderJpaAdapter.saveOrder(readyOrder);

        assertSame(readyOrder, result);

        verify(orderRepository).save(entityCaptor.capture());
        OrderEntity persisted = entityCaptor.getValue();
        assertSame(readyEntity, persisted);
        assertEquals(GENERATED_ID, persisted.getId());
        assertEquals(OrderEntityTestBuilder.PIN, persisted.getPin());
        assertEquals(OrderStatus.READY, persisted.getStatus());
        assertThat(persisted).usingRecursiveComparison()
                .isEqualTo(OrderEntityTestBuilder.anOrder()
                        .withChefId(CHEF_ID).withStatus(OrderStatus.READY).withPin(OrderEntityTestBuilder.PIN).build());
    }
}
