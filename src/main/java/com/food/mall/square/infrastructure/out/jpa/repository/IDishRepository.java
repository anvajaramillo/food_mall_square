package com.food.mall.square.infrastructure.out.jpa.repository;

import com.food.mall.square.infrastructure.out.jpa.entity.DishEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IDishRepository extends JpaRepository<DishEntity, Long> {

    @EntityGraph(attributePaths = {"category", "restaurant"})
    List<DishEntity> findAllByRestaurantIdAndActiveTrue(Long restaurantId, Pageable pageable);

    @EntityGraph(attributePaths = {"category", "restaurant"})
    List<DishEntity> findAllByRestaurantIdAndCategoryIdAndActiveTrue(Long restaurantId, Long categoryId,
                                                                     Pageable pageable);
}
