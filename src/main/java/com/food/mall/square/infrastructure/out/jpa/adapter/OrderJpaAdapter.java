package com.food.mall.square.infrastructure.out.jpa.adapter;

import com.food.mall.square.domain.model.OrderModel;
import com.food.mall.square.domain.spi.persistence.IOrderPersistencePort;
import com.food.mall.square.infrastructure.out.jpa.entity.OrderEntity;
import com.food.mall.square.infrastructure.out.jpa.mapper.IOrderMapper;
import com.food.mall.square.infrastructure.out.jpa.repository.IOrderRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import static com.food.mall.square.domain.model.OrderStatus.IN_PROGRESS_STATUSES;

@Component
@AllArgsConstructor
public class OrderJpaAdapter implements IOrderPersistencePort {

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
}