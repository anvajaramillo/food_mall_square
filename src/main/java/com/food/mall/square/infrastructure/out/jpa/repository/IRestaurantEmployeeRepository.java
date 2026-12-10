package com.food.mall.square.infrastructure.out.jpa.repository;

import com.food.mall.square.infrastructure.out.jpa.entity.RestaurantEmployeeEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IRestaurantEmployeeRepository extends JpaRepository<RestaurantEmployeeEntity, Long> {

    boolean existsByEmployeeIdAndRestaurantId(Long employeeId, Long restaurantId);
}