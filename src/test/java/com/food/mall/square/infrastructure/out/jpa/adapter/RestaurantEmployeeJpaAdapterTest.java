package com.food.mall.square.infrastructure.out.jpa.adapter;

import com.food.mall.square.infrastructure.out.jpa.repository.IRestaurantEmployeeRepository;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RestaurantEmployeeJpaAdapterTest {

    private static final Long EMPLOYEE_ID = 4L;
    private static final Long RESTAURANT_ID = 15L;

    @Mock
    private IRestaurantEmployeeRepository restaurantEmployeeRepository;
    @InjectMocks
    private RestaurantEmployeeJpaAdapter restaurantEmployeeJpaAdapter;

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void isEmployeeOfRestaurantShouldReturnRepositoryResult(boolean linked) {
        when(restaurantEmployeeRepository.existsByEmployeeIdAndRestaurantId(EMPLOYEE_ID, RESTAURANT_ID))
                .thenReturn(linked);

        assertEquals(linked, restaurantEmployeeJpaAdapter.isEmployeeOfRestaurant(EMPLOYEE_ID, RESTAURANT_ID));

        // the arguments keep their order: employee first, restaurant second
        verify(restaurantEmployeeRepository).existsByEmployeeIdAndRestaurantId(EMPLOYEE_ID, RESTAURANT_ID);
    }
}
