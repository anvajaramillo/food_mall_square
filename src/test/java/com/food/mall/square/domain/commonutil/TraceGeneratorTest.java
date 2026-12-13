package com.food.mall.square.domain.commonutil;

import com.food.mall.square.domain.api.IRestaurantServicePort;
import com.food.mall.square.domain.model.OrderModel;
import com.food.mall.square.domain.model.OrderStatus;
import com.food.mall.square.domain.model.RestaurantModel;
import com.food.mall.square.domain.model.TraceModel;
import com.food.mall.square.domain.model.builder.OrderModelTestBuilder;
import com.food.mall.square.domain.model.builder.RestaurantModelTestBuilder;
import com.food.mall.square.domain.model.builder.TraceModelTestBuilder;
import com.food.mall.square.domain.spi.webclient.ITraceWebClientPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TraceGeneratorTest {

    private static final Long CHEF_ID = 4L;
    private static final LocalDateTime NOW = TraceModelTestBuilder.END_AT;

    @Mock
    private IRestaurantServicePort restaurantService;
    @Mock
    private ITraceWebClientPort traceClient;
    @Mock
    private DateUtil dateUtil;
    @InjectMocks
    private TraceGenerator traceGenerator;

    @Captor
    private ArgumentCaptor<TraceModel> traceCaptor;

    // the generator never modifies them, but each test gets fresh instances
    private final RestaurantModel restaurant = RestaurantModelTestBuilder.aRestaurant().build();
    private final OrderModel pendingOrder = OrderModelTestBuilder.anOrder().build();

    // ---------- Trace content ----------

    @Test
    void sendTraceShouldSendTheOrderDataWithTheOwnerOfItsRestaurant() {
        givenRestaurantOfTheOrder();

        traceGenerator.sendTrace(pendingOrder);

        verify(traceClient).sendTrace(traceCaptor.capture());
        assertThat(traceCaptor.getValue()).usingRecursiveComparison()
                .isEqualTo(TraceModelTestBuilder.aTrace()
                        .withOrderId(pendingOrder.getId())
                        .withRestaurantId(restaurant.getId())
                        .withClientId(pendingOrder.getClientId())
                        .withOwnerId(restaurant.getOwnerId())
                        .withInitAt(pendingOrder.getDateTime())
                        .build());
    }

    @Test
    void sendTraceShouldLookUpTheOwnerBeforeSending() {
        givenRestaurantOfTheOrder();

        traceGenerator.sendTrace(pendingOrder);

        InOrder inOrder = inOrder(restaurantService, traceClient);
        inOrder.verify(restaurantService).getRestaurantById(pendingOrder.getRestaurantId());
        inOrder.verify(traceClient).sendTrace(any(TraceModel.class));
    }

    // ---------- End date ----------

    // only READY closes the time measured for the average; the other statuses send no end date
    // (traceability keeps the first endAt it receives)
    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = "READY", mode = EnumSource.Mode.EXCLUDE)
    void sendTraceShouldNotSetEndAtWhenTheOrderIsNotReady(OrderStatus status) {
        givenRestaurantOfTheOrder();
        OrderModel order = anOrderTakenByTheChef(status);

        traceGenerator.sendTrace(order);

        verify(traceClient).sendTrace(traceCaptor.capture());
        TraceModel trace = traceCaptor.getValue();
        assertEquals(status.getKey(), trace.getStatus());
        assertEquals(CHEF_ID, trace.getEmployeeId());
        assertNull(trace.getEndAt());
        verifyNoInteractions(dateUtil);
    }

    @Test
    void sendTraceShouldSetEndAtToNowWhenTheOrderIsReady() {
        givenRestaurantOfTheOrder();
        when(dateUtil.now()).thenReturn(NOW);
        OrderModel readyOrder = anOrderTakenByTheChef(OrderStatus.READY);

        traceGenerator.sendTrace(readyOrder);

        verify(traceClient).sendTrace(traceCaptor.capture());
        // the creation date of the order is kept as initAt and now is the end date
        assertThat(traceCaptor.getValue()).usingRecursiveComparison()
                .isEqualTo(TraceModelTestBuilder.aReadyTrace()
                        .withOrderId(readyOrder.getId())
                        .withRestaurantId(restaurant.getId())
                        .withClientId(readyOrder.getClientId())
                        .withOwnerId(restaurant.getOwnerId())
                        .withEmployeeId(CHEF_ID)
                        .withInitAt(readyOrder.getDateTime())
                        .withEndAt(NOW)
                        .build());
    }

    // ---------- Errors never reach the caller ----------

    @Test
    void sendTraceShouldNotThrowNorSendWhenTheRestaurantCannotBeRead() {
        when(restaurantService.getRestaurantById(pendingOrder.getRestaurantId()))
                .thenThrow(new RuntimeException("restaurant not found"));

        assertDoesNotThrow(() -> traceGenerator.sendTrace(pendingOrder));

        verifyNoInteractions(traceClient);
    }

    @Test
    void sendTraceShouldNotThrowWhenTheTraceClientFails() {
        givenRestaurantOfTheOrder();
        doThrow(new RuntimeException("task rejected")).when(traceClient).sendTrace(any(TraceModel.class));

        assertDoesNotThrow(() -> traceGenerator.sendTrace(pendingOrder));
    }

    // ---------- Helpers ----------

    private void givenRestaurantOfTheOrder() {
        when(restaurantService.getRestaurantById(pendingOrder.getRestaurantId())).thenReturn(restaurant);
    }

    private static OrderModel anOrderTakenByTheChef(OrderStatus status) {
        return OrderModelTestBuilder.anOrder()
                .withStatus(status)
                .withChefId(CHEF_ID)
                .build();
    }
}
