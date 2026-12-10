package com.food.mall.square.infrastructure.out.jpa.repository;

import com.food.mall.square.domain.model.OrderStatus;
import com.food.mall.square.infrastructure.out.jpa.entity.OrderEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface IOrderRepository extends JpaRepository<OrderEntity, Long> {

    boolean existsByClientIdAndStatusIn(Long clientId, Collection<OrderStatus> statuses);

    Slice<OrderEntity> findAllByRestaurantIdAndStatus(Long restaurantId, OrderStatus status, Pageable pageable);
}