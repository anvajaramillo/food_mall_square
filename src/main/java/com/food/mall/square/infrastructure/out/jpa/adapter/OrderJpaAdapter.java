package com.food.mall.square.infrastructure.out.jpa.adapter;

import com.food.mall.square.domain.model.OrderModel;
import com.food.mall.square.domain.model.OrderStatus;
import com.food.mall.square.domain.model.PageModel;
import com.food.mall.square.domain.spi.persistence.IOrderPersistencePort;
import com.food.mall.square.infrastructure.out.jpa.entity.OrderEntity;
import com.food.mall.square.infrastructure.out.jpa.mapper.IOrderMapper;
import com.food.mall.square.infrastructure.out.jpa.repository.IOrderRepository;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.List;

import static com.food.mall.square.domain.model.OrderStatus.IN_PROGRESS_STATUSES;

@Component
@AllArgsConstructor
public class OrderJpaAdapter implements IOrderPersistencePort {

    private static final String DATE_TIME_FIELD = "dateTime";

    private final IOrderRepository orderRepository;
    private final IOrderMapper orderMapper;

    @Override
    public OrderModel createOrder(OrderModel order) {
        OrderEntity savedOrder = orderRepository.save(orderMapper.toEntity(order));
        return orderMapper.toModel(savedOrder);
    }

    @Override
    public boolean existsOrderInProgressByClientId(Long clientId) {
        return orderRepository.existsByClientIdAndStatusIn(clientId, IN_PROGRESS_STATUSES);
    }

    @Override
    public PageModel<OrderModel> getOrdersByRestaurantAndStatus(Long restaurantId, OrderStatus status, int page, int size) {
        // oldest orders first, so the kitchen attends them in arrival order
        Sort byDateTime = Sort.by(Sort.Order.asc(DATE_TIME_FIELD));
        Slice<OrderEntity> orders = orderRepository.findAllByRestaurantIdAndStatus(
                restaurantId, status, PageRequest.of(page - 1, size, byDateTime));
        return PageModel.of(orderMapper.toModelList(orders.getContent()), page, size, orders.hasNext());
    }
}