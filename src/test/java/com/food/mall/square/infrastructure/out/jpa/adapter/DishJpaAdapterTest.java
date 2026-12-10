package com.food.mall.square.infrastructure.out.jpa.adapter;

import com.food.mall.square.domain.model.DishModel;
import com.food.mall.square.domain.model.PageModel;
import com.food.mall.square.domain.model.builder.DishModelTestBuilder;
import com.food.mall.square.infrastructure.out.jpa.entity.DishEntity;
import com.food.mall.square.infrastructure.out.jpa.entity.builder.DishEntityTestBuilder;
import com.food.mall.square.infrastructure.out.jpa.exception.DishNotFoundException;
import com.food.mall.square.infrastructure.out.jpa.mapper.IDishMapper;
import com.food.mall.square.infrastructure.out.jpa.repository.IDishRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SliceImpl;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DishJpaAdapterTest {

    private static final Long GENERATED_ID = 1L;
    private static final Long NON_EXISTENT_ID = 999L;
    private static final Integer UPDATED_PRICE = 35000;
    private static final String DISH_NOT_FOUND_MESSAGE = "El plato no existe";
    private static final Long RESTAURANT_ID = 15L;
    private static final Long CATEGORY_ID = 2L;
    private static final int PAGE_SIZE = 10;
    private static final Sort BY_NAME_IGNORE_CASE = Sort.by(Sort.Order.asc("name").ignoreCase());
    private static final List<Long> REQUESTED_DISH_IDS = List.of(1L, 2L, 3L);

    @Mock
    private IDishMapper dishMapper;
    @Mock
    private IDishRepository dishRepository;
    @InjectMocks
    private DishJpaAdapter dishJpaAdapter;

    @Captor
    private ArgumentCaptor<DishEntity> entityCaptor;

    // Dish ready to persist: full category and restaurant, active already set by the use case
    private static final DishModel dishToSave = DishModelTestBuilder.aDish().withId(null).build();
    private static final DishModel savedDish = DishModelTestBuilder.aDish().withId(GENERATED_ID).build();
    private static final DishEntity entityToSave = DishEntityTestBuilder.aNewDish().build();
    private static final DishEntity savedEntity = DishEntityTestBuilder.aDish().withId(GENERATED_ID).build();
    private static final DishModel dishToUpdate = DishModelTestBuilder.aDish().withPrice(UPDATED_PRICE).build();
    private static final DishEntity entityToUpdate = DishEntityTestBuilder.aDish().withPrice(UPDATED_PRICE).build();

    @Test
    void saveDishShouldSaveAndReturnMappedModel() {
        when(dishMapper.toEntity(dishToSave)).thenReturn(entityToSave);
        when(dishRepository.save(entityToSave)).thenReturn(savedEntity);
        when(dishMapper.toModel(savedEntity)).thenReturn(savedDish);

        DishModel result = dishJpaAdapter.saveDish(dishToSave);

        assertSame(savedDish, result);
        assertEquals(GENERATED_ID, result.getId());
        assertTrue(result.getActive());

        // Verifies the flow: model -> entity -> save -> model
        InOrder order = inOrder(dishMapper, dishRepository);
        order.verify(dishMapper).toEntity(dishToSave);
        order.verify(dishRepository).save(entityCaptor.capture());
        order.verify(dishMapper).toModel(savedEntity);

        // The repository receives the entity built by the mapper, with its values untouched
        DishEntity persisted = entityCaptor.getValue();
        assertSame(entityToSave, persisted);
        assertNull(persisted.getId());
        assertThat(persisted).usingRecursiveComparison()
                .isEqualTo(DishEntityTestBuilder.aNewDish().build());
    }

    @Test
    void saveDishShouldPropagateExceptionWhenSaveFails() {
        when(dishMapper.toEntity(dishToSave)).thenReturn(entityToSave);
        when(dishRepository.save(entityToSave))
                .thenThrow(new DataIntegrityViolationException("null value in column active"));

        assertThrows(DataIntegrityViolationException.class,
                () -> dishJpaAdapter.saveDish(dishToSave));

        verify(dishMapper, never()).toModel(any());
    }

    @Test
    void getDishByIdShouldReturnMappedModelWhenDishExists() {
        when(dishRepository.findById(GENERATED_ID)).thenReturn(Optional.of(savedEntity));
        when(dishMapper.toModel(savedEntity)).thenReturn(savedDish);

        DishModel result = dishJpaAdapter.getDishById(GENERATED_ID);

        assertSame(savedDish, result);
        verify(dishRepository).findById(GENERATED_ID);
        verify(dishMapper).toModel(savedEntity);
    }

    @Test
    void getDishByIdShouldThrowDishNotFoundExceptionWhenDishDoesNotExist() {
        when(dishRepository.findById(NON_EXISTENT_ID)).thenReturn(Optional.empty());

        DishNotFoundException exception = assertThrows(DishNotFoundException.class,
                () -> dishJpaAdapter.getDishById(NON_EXISTENT_ID));

        assertEquals(DISH_NOT_FOUND_MESSAGE, exception.getMessage());
        verify(dishMapper, never()).toModel(any());
    }

    @Test
    void updateDishShouldSaveExistingEntityAndReturnMappedModel() {
        when(dishMapper.toEntity(dishToUpdate)).thenReturn(entityToUpdate);
        when(dishRepository.save(entityToUpdate)).thenReturn(entityToUpdate);
        when(dishMapper.toModel(entityToUpdate)).thenReturn(dishToUpdate);

        DishModel result = dishJpaAdapter.saveDish(dishToUpdate);

        assertSame(dishToUpdate, result);
        assertEquals(GENERATED_ID, result.getId());
        assertEquals(UPDATED_PRICE, result.getPrice());

        // The entity sent to save keeps its id, so JPA performs an UPDATE
        InOrder order = inOrder(dishMapper, dishRepository);
        order.verify(dishMapper).toEntity(dishToUpdate);
        order.verify(dishRepository).save(entityCaptor.capture());
        order.verify(dishMapper).toModel(entityToUpdate);

        // The entity sent to the repository keeps its id and carries the new price
        DishEntity persisted = entityCaptor.getValue();
        assertSame(entityToUpdate, persisted);
        assertEquals(GENERATED_ID, persisted.getId());
        assertEquals(UPDATED_PRICE, persisted.getPrice());
        assertThat(persisted).usingRecursiveComparison()
                .isEqualTo(DishEntityTestBuilder.aDish().withPrice(UPDATED_PRICE).build());
    }

    @Test
    void updateDishShouldPropagateExceptionWhenSaveFails() {
        when(dishMapper.toEntity(dishToUpdate)).thenReturn(entityToUpdate);
        when(dishRepository.save(entityToUpdate))
                .thenThrow(new DataIntegrityViolationException("constraint violation"));

        assertThrows(DataIntegrityViolationException.class,
                () -> dishJpaAdapter.saveDish(dishToUpdate));

        verify(dishMapper, never()).toModel(any());
    }

    // ---------- Get active dishes by restaurant ----------

    @ParameterizedTest
    @CsvSource({"1, 0", "2, 1", "5, 4"})
    void getActiveDishesByRestaurantShouldRequestZeroBasedPageSortedByName(int apiPage, int springPage) {
        List<DishEntity> entities = List.of(savedEntity);
        List<DishModel> models = List.of(savedDish);
        // PageRequest.equals compares page, size and sort (including ignoreCase); strict stubs fail on any mismatch
        Pageable expectedPageable = PageRequest.of(springPage, PAGE_SIZE, BY_NAME_IGNORE_CASE);
        when(dishRepository.findAllByRestaurantIdAndActiveTrue(RESTAURANT_ID, expectedPageable))
                .thenReturn(new SliceImpl<>(entities, expectedPageable, false));
        when(dishMapper.toModelList(entities)).thenReturn(models);

        PageModel<DishModel> result = dishJpaAdapter.getActiveDishesByRestaurant(RESTAURANT_ID, apiPage, PAGE_SIZE);

        assertEquals(models, result.getContent());
        // the domain page keeps the 1-based page received from the API
        assertEquals(apiPage, result.getPage());
        assertEquals(PAGE_SIZE, result.getSize());
        verify(dishRepository, never()).findAllByRestaurantIdAndCategoryIdAndActiveTrue(any(), any(), any());
    }

    @ParameterizedTest
    @CsvSource({"true, false", "false, true"})
    void getActiveDishesByRestaurantShouldMarkLastPageFromSliceHasNext(boolean hasNext, boolean expectedLast) {
        List<DishEntity> entities = List.of(savedEntity);
        Pageable pageable = PageRequest.of(0, PAGE_SIZE, BY_NAME_IGNORE_CASE);
        when(dishRepository.findAllByRestaurantIdAndActiveTrue(RESTAURANT_ID, pageable))
                .thenReturn(new SliceImpl<>(entities, pageable, hasNext));
        when(dishMapper.toModelList(entities)).thenReturn(List.of(savedDish));

        PageModel<DishModel> result = dishJpaAdapter.getActiveDishesByRestaurant(RESTAURANT_ID, 1, PAGE_SIZE);

        assertEquals(expectedLast, result.isLast());
    }

    @Test
    void getActiveDishesByRestaurantShouldReturnEmptyLastPageWhenPageHasNoData() {
        List<DishEntity> noEntities = List.of();
        Pageable pageable = PageRequest.of(99, PAGE_SIZE, BY_NAME_IGNORE_CASE);
        when(dishRepository.findAllByRestaurantIdAndActiveTrue(RESTAURANT_ID, pageable))
                .thenReturn(new SliceImpl<>(noEntities, pageable, false));
        when(dishMapper.toModelList(noEntities)).thenReturn(List.of());

        PageModel<DishModel> result = dishJpaAdapter.getActiveDishesByRestaurant(RESTAURANT_ID, 100, PAGE_SIZE);

        assertTrue(result.getContent().isEmpty());
        assertTrue(result.isLast());
    }

    // ---------- Get active dishes by restaurant and category ----------

    @ParameterizedTest
    @CsvSource({"1, 0", "3, 2"})
    void getActiveDishesByRestaurantAndCategoryShouldRequestZeroBasedPageSortedByName(int apiPage, int springPage) {
        List<DishEntity> entities = List.of(savedEntity);
        List<DishModel> models = List.of(savedDish);
        Pageable expectedPageable = PageRequest.of(springPage, PAGE_SIZE, BY_NAME_IGNORE_CASE);
        when(dishRepository.findAllByRestaurantIdAndCategoryIdAndActiveTrue(RESTAURANT_ID, CATEGORY_ID, expectedPageable))
                .thenReturn(new SliceImpl<>(entities, expectedPageable, true));
        when(dishMapper.toModelList(entities)).thenReturn(models);

        PageModel<DishModel> result = dishJpaAdapter.getActiveDishesByRestaurantAndCategory(
                RESTAURANT_ID, CATEGORY_ID, apiPage, PAGE_SIZE);

        assertEquals(models, result.getContent());
        assertEquals(apiPage, result.getPage());
        assertFalse(result.isLast());
        verify(dishRepository, never()).findAllByRestaurantIdAndActiveTrue(any(), any());
    }

    @Test
    void getActiveDishesByRestaurantAndCategoryShouldReturnEmptyLastPageWhenPageHasNoData() {
        List<DishEntity> noEntities = List.of();
        Pageable pageable = PageRequest.of(99, PAGE_SIZE, BY_NAME_IGNORE_CASE);
        when(dishRepository.findAllByRestaurantIdAndCategoryIdAndActiveTrue(RESTAURANT_ID, CATEGORY_ID, pageable))
                .thenReturn(new SliceImpl<>(noEntities, pageable, false));
        when(dishMapper.toModelList(noEntities)).thenReturn(List.of());

        PageModel<DishModel> result = dishJpaAdapter.getActiveDishesByRestaurantAndCategory(
                RESTAURANT_ID, CATEGORY_ID, 100, PAGE_SIZE);

        assertTrue(result.getContent().isEmpty());
        assertTrue(result.isLast());
    }

    // ---------- Active dish ids by ids and restaurant ----------

    @Test
    void getActiveDishIdsByIdsAndRestaurantShouldReturnRepositoryIds() {
        // dish 3 is missing, inactive or from another restaurant, so the query does not return it
        List<Long> validIds = List.of(1L, 2L);
        when(dishRepository.findActiveIdsByIdsAndRestaurant(REQUESTED_DISH_IDS, RESTAURANT_ID)).thenReturn(validIds);

        List<Long> result = dishJpaAdapter.getActiveDishIdsByIdsAndRestaurant(REQUESTED_DISH_IDS, RESTAURANT_ID);

        assertSame(validIds, result);
        verify(dishRepository).findActiveIdsByIdsAndRestaurant(REQUESTED_DISH_IDS, RESTAURANT_ID);
        // only ids are queried: no entity is loaded nor mapped
        verify(dishMapper, never()).toModelList(any());
    }

    @Test
    void getActiveDishIdsByIdsAndRestaurantShouldReturnEmptyListWhenNoDishIsValid() {
        when(dishRepository.findActiveIdsByIdsAndRestaurant(REQUESTED_DISH_IDS, RESTAURANT_ID)).thenReturn(List.of());

        List<Long> result = dishJpaAdapter.getActiveDishIdsByIdsAndRestaurant(REQUESTED_DISH_IDS, RESTAURANT_ID);

        assertTrue(result.isEmpty());
    }
}