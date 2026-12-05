package com.food.mall.square.infrastructure.out.jpa.repository;

import com.food.mall.square.infrastructure.out.jpa.entity.DishEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IDishRepository extends JpaRepository<DishEntity, Long> {
}
