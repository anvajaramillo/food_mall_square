package com.food.mall.square.infrastructure.out.jpa.adapter;

import com.food.mall.square.domain.model.PageModel;
import com.food.mall.square.domain.model.RestaurantModel;
import com.food.mall.square.domain.model.builder.RestaurantModelTestBuilder;
import com.food.mall.square.infrastructure.out.jpa.entity.RestaurantEntity;
import com.food.mall.square.infrastructure.out.jpa.entity.builder.RestaurantEntityTestBuilder;
import com.food.mall.square.infrastructure.out.jpa.exception.RestaurantNotFoundException;
import com.food.mall.square.infrastructure.out.jpa.mapper.IRestaurantMapper;
import com.food.mall.square.infrastructure.out.jpa.repository.IRestaurantRepository;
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
class RestaurantJpaAdapterTest {

    private static final Long GENERATED_ID = 1L;
    private static final Long NON_EXISTENT_ID = 999L;
    private static final String DUPLICATE_NIT_MESSAGE = "duplicate key value violates unique constraint on nit";

    private static final String RESTAURANT_NIT = "900123456";
    private static final String NON_EXISTENT_NIT = "111111111";
    private static final String RESTAURANT_NOT_FOUND_MESSAGE = "Resturante no existe";

    private static final int PAGE_SIZE = 10;
    private static final Sort BY_NAME_IGNORE_CASE = Sort.by(Sort.Order.asc("name").ignoreCase());

    @Mock
    private IRestaurantRepository restaurantRepository;
    @Mock
    private IRestaurantMapper restaurantMapper;
    @InjectMocks
    private RestaurantJpaAdapter restaurantJpaAdapter;

    @Captor
    private ArgumentCaptor<RestaurantEntity> entityCaptor;

    private static final RestaurantModel restaurantToSave = RestaurantModelTestBuilder.aNewRestaurant().build();
    private static final RestaurantModel savedRestaurant = RestaurantModelTestBuilder.aRestaurant().withId(GENERATED_ID).build();
    private static final RestaurantEntity entityToSave = RestaurantEntityTestBuilder.aNewRestaurant().build();
    private static final RestaurantEntity savedEntity = RestaurantEntityTestBuilder.aRestaurant().withId(GENERATED_ID).build();

    // ---------- Create restaurant ----------

    @Test
    void createRestaurantShouldSaveAndReturnMappedModel() {
        when(restaurantMapper.toEntity(restaurantToSave)).thenReturn(entityToSave);
        when(restaurantRepository.save(entityToSave)).thenReturn(savedEntity);
        when(restaurantMapper.toModel(savedEntity)).thenReturn(savedRestaurant);

        RestaurantModel result = restaurantJpaAdapter.createRestaurant(restaurantToSave);

        assertSame(savedRestaurant, result);
        assertEquals(GENERATED_ID, result.getId());
        assertEquals(restaurantToSave.getNit(), result.getNit());
        assertEquals(restaurantToSave.getOwnerId(), result.getOwnerId());

        // Verifies the flow: model -> entity -> save -> model
        InOrder order = inOrder(restaurantMapper, restaurantRepository);
        order.verify(restaurantMapper).toEntity(restaurantToSave);
        order.verify(restaurantRepository).save(entityCaptor.capture());
        order.verify(restaurantMapper).toModel(savedEntity);

        // The repository receives the entity built by the mapper, with its values untouched
        RestaurantEntity persisted = entityCaptor.getValue();
        assertSame(entityToSave, persisted);
        assertNull(persisted.getId());
        assertEquals(restaurantToSave.getNit(), persisted.getNit());
        assertEquals(restaurantToSave.getOwnerId(), persisted.getOwnerId());
        assertThat(persisted).usingRecursiveComparison()
                .isEqualTo(RestaurantEntityTestBuilder.aNewRestaurant().build());
    }

    @Test
    void createRestaurantShouldPropagateExceptionWhenNitIsDuplicated() {
        when(restaurantMapper.toEntity(restaurantToSave)).thenReturn(entityToSave);
        when(restaurantRepository.save(entityToSave))
                .thenThrow(new DataIntegrityViolationException(DUPLICATE_NIT_MESSAGE));

        assertThrows(DataIntegrityViolationException.class,
                () -> restaurantJpaAdapter.createRestaurant(restaurantToSave));

        verify(restaurantMapper, never()).toModel(any());
    }

    // ---------- Get restaurant by NIT ----------

    @Test
    void getRestaurantByNitShouldReturnMappedModelWhenRestaurantExists() {
        when(restaurantRepository.findByNit(RESTAURANT_NIT)).thenReturn(Optional.of(savedEntity));
        when(restaurantMapper.toModel(savedEntity)).thenReturn(savedRestaurant);

        RestaurantModel result = restaurantJpaAdapter.getRestaurantByNit(RESTAURANT_NIT);

        assertSame(savedRestaurant, result);
        verify(restaurantRepository).findByNit(RESTAURANT_NIT);
    }

    @Test
    void getRestaurantByNitShouldThrowRestaurantNotFoundExceptionWhenNitDoesNotExist() {
        when(restaurantRepository.findByNit(NON_EXISTENT_NIT)).thenReturn(Optional.empty());

        RestaurantNotFoundException exception = assertThrows(RestaurantNotFoundException.class,
                () -> restaurantJpaAdapter.getRestaurantByNit(NON_EXISTENT_NIT));

        assertEquals(RESTAURANT_NOT_FOUND_MESSAGE, exception.getMessage());
        verify(restaurantMapper, never()).toModel(any());
    }

    // ---------- Get restaurants ----------

    @ParameterizedTest
    @CsvSource({"1, 0", "2, 1", "5, 4"})
    void getRestaurantsShouldRequestZeroBasedPageSortedByNameIgnoringCase(int apiPage, int springPage) {
        List<RestaurantEntity> entities = List.of(savedEntity);
        List<RestaurantModel> models = List.of(savedRestaurant);
        // PageRequest.equals compares page, size and sort (including ignoreCase); strict stubs fail on any mismatch
        Pageable expectedPageable = PageRequest.of(springPage, PAGE_SIZE, BY_NAME_IGNORE_CASE);
        when(restaurantRepository.findAllBy(expectedPageable))
                .thenReturn(new SliceImpl<>(entities, expectedPageable, false));
        when(restaurantMapper.toModelList(entities)).thenReturn(models);

        PageModel<RestaurantModel> result = restaurantJpaAdapter.getRestaurants(apiPage, PAGE_SIZE);

        assertEquals(models, result.getContent());
        // the domain page keeps the 1-based page received from the API
        assertEquals(apiPage, result.getPage());
        assertEquals(PAGE_SIZE, result.getSize());
    }

    @ParameterizedTest
    @CsvSource({"true, false", "false, true"})
    void getRestaurantsShouldMarkLastPageFromSliceHasNext(boolean hasNext, boolean expectedLast) {
        List<RestaurantEntity> entities = List.of(savedEntity);
        Pageable pageable = PageRequest.of(0, PAGE_SIZE, BY_NAME_IGNORE_CASE);
        when(restaurantRepository.findAllBy(pageable)).thenReturn(new SliceImpl<>(entities, pageable, hasNext));
        when(restaurantMapper.toModelList(entities)).thenReturn(List.of(savedRestaurant));

        PageModel<RestaurantModel> result = restaurantJpaAdapter.getRestaurants(1, PAGE_SIZE);

        assertEquals(expectedLast, result.isLast());
    }

    @Test
    void getRestaurantsShouldReturnEmptyLastPageWhenPageHasNoData() {
        List<RestaurantEntity> noEntities = List.of();
        Pageable pageable = PageRequest.of(99, PAGE_SIZE, BY_NAME_IGNORE_CASE);
        when(restaurantRepository.findAllBy(pageable)).thenReturn(new SliceImpl<>(noEntities, pageable, false));
        when(restaurantMapper.toModelList(noEntities)).thenReturn(List.of());

        PageModel<RestaurantModel> result = restaurantJpaAdapter.getRestaurants(100, PAGE_SIZE);

        assertTrue(result.getContent().isEmpty());
        assertTrue(result.isLast());
        assertFalse(result.isFirst());
    }

    // ---------- Get restaurant by id ----------

    @Test
    void getRestaurantByIdShouldReturnMappedModelWhenRestaurantExists() {
        when(restaurantRepository.findById(GENERATED_ID)).thenReturn(Optional.of(savedEntity));
        when(restaurantMapper.toModel(savedEntity)).thenReturn(savedRestaurant);

        RestaurantModel result = restaurantJpaAdapter.getRestaurantById(GENERATED_ID);

        assertSame(savedRestaurant, result);
        verify(restaurantRepository).findById(GENERATED_ID);
    }

    @Test
    void getRestaurantByIdShouldThrowRestaurantNotFoundExceptionWhenIdDoesNotExist() {
        when(restaurantRepository.findById(NON_EXISTENT_ID)).thenReturn(Optional.empty());

        RestaurantNotFoundException exception = assertThrows(RestaurantNotFoundException.class,
                () -> restaurantJpaAdapter.getRestaurantById(NON_EXISTENT_ID));

        assertEquals(RESTAURANT_NOT_FOUND_MESSAGE, exception.getMessage());
        verify(restaurantMapper, never()).toModel(any());
    }
}