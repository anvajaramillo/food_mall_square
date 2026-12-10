package com.food.mall.square.application.mapper;

import com.food.mall.square.application.dto.builder.response.DishResponseDtoTestBuilder;
import com.food.mall.square.application.dto.response.DishResponseDto;
import com.food.mall.square.application.dto.response.PageResponseDto;
import com.food.mall.square.domain.model.DishModel;
import com.food.mall.square.domain.model.PageModel;
import com.food.mall.square.domain.model.builder.CategoryModelTestBuilder;
import com.food.mall.square.domain.model.builder.DishModelTestBuilder;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class IDishDtoMapperTest {

    // Real MapStruct implementation: stateless, so it can be shared
    private static final IDishDtoMapper mapper = Mappers.getMapper(IDishDtoMapper.class);

    private static final DishModel dish = DishModelTestBuilder.aDish().build();

    @Test
    void toMenuResponseShouldHideIdActiveAndRestaurantData() {
        DishResponseDto expected = DishResponseDtoTestBuilder.aMenuDishResponse().build();

        DishResponseDto result = mapper.toMenuResponse(dish);

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void toMenuResponseListShouldMapEveryElementAsMenuDishKeepingOrder() {
        DishModel dessert = DishModelTestBuilder.aDish()
                .withId(2L)
                .withName("Arroz con leche")
                .withCategory(CategoryModelTestBuilder.aCategory().withId(5L).withName("POSTRES").build())
                .build();
        List<DishResponseDto> expected = List.of(
                DishResponseDtoTestBuilder.aMenuDishResponse().build(),
                DishResponseDtoTestBuilder.aMenuDishResponse()
                        .withName("Arroz con leche")
                        .withCategoryName("POSTRES")
                        .build());

        List<DishResponseDto> result = mapper.toMenuResponseList(List.of(dish, dessert));

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void toMenuResponseListShouldReturnEmptyListWhenThereAreNoDishes() {
        assertThat(mapper.toMenuResponseList(List.of())).isEmpty();
    }

    @Test
    void toResponseShouldStillMapAllFields() {
        // Guards against the @Named menu mapping leaking into the create/update responses
        DishResponseDto expected = DishResponseDtoTestBuilder.aDishResponse().build();

        DishResponseDto result = mapper.toResponse(dish);

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void toPageResponseShouldCopyPaginationInfoAndMapContentWithGivenMapper() {
        PageModel<DishModel> dishesPage = PageModel.of(List.of(dish), 2, 5, false);
        List<DishResponseDto> expectedContent = List.of(DishResponseDtoTestBuilder.aMenuDishResponse().build());

        PageResponseDto<DishResponseDto> result = mapper.toPageResponse(dishesPage, mapper::toMenuResponseList);

        assertThat(result.content()).usingRecursiveComparison().isEqualTo(expectedContent);
        assertThat(result.page()).isEqualTo(2);
        assertThat(result.size()).isEqualTo(5);
        assertThat(result.numberOfElements()).isEqualTo(1);
        assertThat(result.first()).isFalse();
        assertThat(result.last()).isTrue();
    }
}