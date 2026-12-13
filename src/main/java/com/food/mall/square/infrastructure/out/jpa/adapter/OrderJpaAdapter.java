package com.food.mall.square.infrastructure.out.jpa.adapter;

import com.food.mall.square.domain.model.OrderModel;
import com.food.mall.square.domain.model.OrderStatus;
import com.food.mall.square.domain.model.PageModel;
import com.food.mall.square.domain.spi.persistence.IOrderPersistencePort;
import com.food.mall.square.infrastructure.out.jpa.entity.OrderEntity;
import com.food.mall.square.infrastructure.out.jpa.exception.OrderNotFoundException;
import com.food.mall.square.infrastructure.out.jpa.mapper.IOrderMapper;
import com.food.mall.square.infrastructure.out.jpa.repository.IOrderRepository;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import static com.food.mall.square.domain.model.OrderStatus.IN_PROGRESS_STATUSES;

@Component
@AllArgsConstructor
public class OrderJpaAdapter implements IOrderPersistencePort {

    private static final String DATE_TIME_FIELD = "dateTime";
    private static final String ORDER_NOT_FOUND = "El pedido no existe";

    private final IOrderRepository orderRepository;
    private final IOrderMapper orderMapper;

    @Override
    public OrderModel saveOrder(OrderModel order) {
        OrderEntity savedOrder = orderRepository.save(orderMapper.toEntity(order));
        return orderMapper.toModel(savedOrder);
    }

    @Override
    public boolean existsOrderInProgressByRestaurantIdAndClientId(Long restaurantId, Long clientId) {
        return orderRepository.existsByRestaurantIdAndClientIdAndStatusIn(restaurantId, clientId, IN_PROGRESS_STATUSES);
    }

    @Override
    public PageModel<OrderModel> getOrdersByRestaurantAndStatus(Long restaurantId, OrderStatus status, int page, int size) {
        // oldest orders first, so the kitchen attends them in arrival order
        Sort byDateTime = Sort.by(Sort.Order.asc(DATE_TIME_FIELD));
        Slice<OrderEntity> orders = orderRepository.findAllByRestaurantIdAndStatus(
                restaurantId, status, PageRequest.of(page - 1, size, byDateTime));
        return PageModel.of(orderMapper.toModelList(orders.getContent()), page, size, orders.hasNext());
    }

    @Override
    public OrderModel getOrderById(Long id) {
        OrderEntity order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(ORDER_NOT_FOUND));
        return orderMapper.toModel(order);
    }
}