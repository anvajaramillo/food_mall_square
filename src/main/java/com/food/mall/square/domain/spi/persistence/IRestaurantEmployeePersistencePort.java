package com.food.mall.square.domain.spi.persistence;

public interface IRestaurantEmployeePersistencePort {

    boolean isEmployeeOfRestaurant(Long employeeId, Long restaurantId);
}
