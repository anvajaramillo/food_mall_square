package com.food.mall.square.infrastructure.out.jpa.repository;

import com.food.mall.square.infrastructure.out.jpa.entity.DishEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface IDishRepository extends JpaRepository<DishEntity, Long> {

    @EntityGraph(attributePaths = {"category", "restaurant"})
    Slice<DishEntity> findAllByRestaurantIdAndActiveTrue(Long restaurantId, Pageable pageable);

    @EntityGraph(attributePaths = {"category", "restaurant"})
    Slice<DishEntity> findAllByRestaurantIdAndCategoryIdAndActiveTrue(Long restaurantId, Long categoryId,
                                                                      Pageable pageable);

    // Only the ids: the order needs to know which requested dishes are valid, not their data
    @Query("SELECT d.id FROM DishEntity d " +
            "WHERE d.id IN :ids AND d.restaurant.id = :restaurantId AND d.active = true")
    List<Long> findActiveIdsByIdsAndRestaurant(@Param("ids") Collection<Long> ids,
                                               @Param("restaurantId") Long restaurantId);
}
