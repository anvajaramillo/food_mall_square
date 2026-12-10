package com.food.mall.square.application.mapper;

import com.food.mall.square.application.dto.builder.response.RestaurantResponseDtoTestBuilder;
import com.food.mall.square.application.dto.response.PageResponseDto;
import com.food.mall.square.application.dto.response.RestaurantResponseDto;
import com.food.mall.square.domain.model.PageModel;
import com.food.mall.square.domain.model.RestaurantModel;
import com.food.mall.square.domain.model.builder.RestaurantModelTestBuilder;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class IRestaurantDtoMapperTest {

    private static final IRestaurantDtoMapper mapper = Mappers.getMapper(IRestaurantDtoMapper.class);
    private static final RestaurantModel restaurant = RestaurantModelTestBuilder.aRestaurant().build();

    @Test
    void toSummaryResponseShouldKeepOnlyNameAndUrlLogo() {
        RestaurantResponseDto expected = RestaurantResponseDtoTestBuilder.aRestaurantSummaryResponse().build();

        RestaurantResponseDto result = mapper.toSummaryResponse(restaurant);

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void toSummaryResponseListShouldReturnEmptyListWhenThereAreNoRestaurants() {
        assertThat(mapper.toSummaryResponseList(List.of())).isEmpty();
    }

    @Test
    void toResponseShouldStillMapAllFields() {
        RestaurantResponseDto expected = RestaurantResponseDtoTestBuilder.aRestaurantResponse().build();

        RestaurantResponseDto result = mapper.toResponse(restaurant);

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void toPageResponseShouldCopyPaginationInfoAndMapContentWithGivenMapper() {
        PageModel<RestaurantModel> restaurantsPage = PageModel.of(List.of(restaurant), 2, 5, false);
        List<RestaurantResponseDto> expectedContent =
                List.of(RestaurantResponseDtoTestBuilder.aRestaurantSummaryResponse().build());

        PageResponseDto<RestaurantResponseDto> result =
                mapper.toPageResponse(restaurantsPage, mapper::toSummaryResponseList);

        assertThat(result.content()).usingRecursiveComparison().isEqualTo(expectedContent);
        assertThat(result.page()).isEqualTo(2);
        assertThat(result.size()).isEqualTo(5);
        assertThat(result.numberOfElements()).isEqualTo(1);
        assertThat(result.first()).isFalse();
        assertThat(result.last()).isTrue();
    }
}