package com.food.mall.square.domain.commonutil;

import com.food.mall.square.domain.api.IRestaurantServicePort;
import com.food.mall.square.domain.model.OrderModel;
import com.food.mall.square.domain.model.OrderStatus;
import com.food.mall.square.domain.model.TraceModel;
import com.food.mall.square.domain.spi.webclient.ITraceWebClientPort;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;

import static com.food.mall.square.domain.model.builder.TraceModelBuilder.aTrace;

@Slf4j
public class TraceGenerator {

    private final IRestaurantServicePort restaurantService;
    private final ITraceWebClientPort traceClient;
    private final DateUtil dateUtil;

    public TraceGenerator(IRestaurantServicePort restaurantService,
                          ITraceWebClientPort traceClient,
                          DateUtil dateUtil) {
        this.restaurantService = restaurantService;
        this.traceClient = traceClient;
        this.dateUtil = dateUtil;
    }

    // Sends the current status of a saved order to the traceability service.
    // The trace is secondary: any error is logged and never reaches the main flow.
    public void sendTrace(OrderModel order) {
        try {
            traceClient.sendTrace(buildTrace(order));
        } catch (RuntimeException ex) {
            log.error("Could not send the trace of order {} with status {}", order.getId(), order.getStatus(), ex);
        }
    }

    private TraceModel buildTrace(OrderModel order) {
        Long ownerId = restaurantService.getRestaurantById(order.getRestaurantId()).getOwnerId();
        LocalDateTime endAt = getEndAt(order.getStatus());
        return aTrace(order, ownerId, endAt);
    }

    // A final status (DELIVERED or CANCELLED) has no outgoing transitions
    private LocalDateTime getEndAt(OrderStatus orderStatus) {
        return orderStatus.allowedTransitions().isEmpty() ? dateUtil.now() : null;
    }

}