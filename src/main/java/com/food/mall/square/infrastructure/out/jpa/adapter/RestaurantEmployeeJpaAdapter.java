package com.food.mall.square.infrastructure.out.jpa.adapter;

import com.food.mall.square.domain.spi.persistence.IRestaurantEmployeePersistencePort;
import com.food.mall.square.infrastructure.out.jpa.repository.IRestaurantEmployeeRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class RestaurantEmployeeJpaAdapter implements IRestaurantEmployeePersistencePort {

    private final IRestaurantEmployeeRepository restaurantEmployeeRepository;

    @Override
    public boolean isEmployeeOfRestaurant(Long employeeId, Long restaurantId) {
        return restaurantEmployeeRepository.existsByEmployeeIdAndRestaurantId(employeeId, restaurantId);
    }
}