package com.food.mall.square.domain.usecase;

import com.food.mall.square.domain.model.CategoryModel;
import com.food.mall.square.domain.model.builder.CategoryModelTestBuilder;
import com.food.mall.square.domain.spi.persistence.ICategoryPersistencePort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryUseCaseTest {

    private static final String CATEGORY_NAME = "PLATOS_FUERTES";

    @Mock
    private ICategoryPersistencePort categoryPersistence;
    @InjectMocks
    private CategoryUseCase categoryUseCase;

    @Test
    void getCategoryByNameShouldDelegateToPersistence() {
        CategoryModel category = CategoryModelTestBuilder.aCategory().build();
        when(categoryPersistence.getCategoryByName(CATEGORY_NAME)).thenReturn(category);

        CategoryModel result = categoryUseCase.getCategoryByName(CATEGORY_NAME);

        assertSame(category, result);
        verify(categoryPersistence).getCategoryByName(CATEGORY_NAME);
    }

    @Test
    void getCategoryByNameShouldPropagateExceptionWhenCategoryDoesNotExist() {
        RuntimeException notFound = new RuntimeException("category not found");
        when(categoryPersistence.getCategoryByName(CATEGORY_NAME)).thenThrow(notFound);

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> categoryUseCase.getCategoryByName(CATEGORY_NAME));

        assertSame(notFound, thrown);
    }
}