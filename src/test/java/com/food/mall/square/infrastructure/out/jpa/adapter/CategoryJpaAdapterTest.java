package com.food.mall.square.infrastructure.out.jpa.adapter;

import com.food.mall.square.domain.model.CategoryModel;
import com.food.mall.square.domain.model.builder.CategoryModelTestBuilder;
import com.food.mall.square.infrastructure.out.jpa.entity.CategoryEntity;
import com.food.mall.square.infrastructure.out.jpa.entity.builder.CategoryEntityTestBuilder;
import com.food.mall.square.infrastructure.out.jpa.exception.CategoryNotFoundException;
import com.food.mall.square.infrastructure.out.jpa.mapper.ICategoryMapper;
import com.food.mall.square.infrastructure.out.jpa.repository.ICategoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryJpaAdapterTest {

    private static final String CATEGORY_NAME = "PLATOS_FUERTES";
    private static final String NON_EXISTENT_CATEGORY = "COMIDA_MARCIANA";
    private static final String CATEGORY_NOT_FOUND_MESSAGE = "Categoría no existe o no es válida";

    @Mock
    private ICategoryMapper categoryMapper;
    @Mock
    private ICategoryRepository categoryRepository;
    @InjectMocks
    private CategoryJpaAdapter categoryJpaAdapter;

    private static final CategoryEntity categoryEntity = CategoryEntityTestBuilder.aCategory().build();
    private static final CategoryModel categoryModel = CategoryModelTestBuilder.aCategory().build();

    @Test
    void getCategoryByNameShouldReturnMappedModelWhenCategoryExists() {
        when(categoryRepository.findByName(CATEGORY_NAME)).thenReturn(Optional.of(categoryEntity));
        when(categoryMapper.toModel(categoryEntity)).thenReturn(categoryModel);

        CategoryModel result = categoryJpaAdapter.getCategoryByName(CATEGORY_NAME);

        assertSame(categoryModel, result);
        verify(categoryRepository).findByName(CATEGORY_NAME);
        verify(categoryMapper).toModel(categoryEntity);
    }

    @Test
    void getCategoryByNameShouldThrowCategoryNotFoundExceptionWhenCategoryDoesNotExist() {
        when(categoryRepository.findByName(NON_EXISTENT_CATEGORY)).thenReturn(Optional.empty());

        CategoryNotFoundException exception = assertThrows(CategoryNotFoundException.class,
                () -> categoryJpaAdapter.getCategoryByName(NON_EXISTENT_CATEGORY));

        assertEquals(CATEGORY_NOT_FOUND_MESSAGE, exception.getMessage());
        verify(categoryMapper, never()).toModel(any());
    }
}