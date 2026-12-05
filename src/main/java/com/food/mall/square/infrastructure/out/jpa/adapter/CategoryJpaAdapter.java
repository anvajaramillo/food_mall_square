package com.food.mall.square.infrastructure.out.jpa.adapter;

import com.food.mall.square.domain.model.CategoryModel;
import com.food.mall.square.domain.spi.persistence.ICategoryPersistencePort;
import com.food.mall.square.infrastructure.out.jpa.entity.CategoryEntity;
import com.food.mall.square.infrastructure.out.jpa.exception.CategoryNotFoundException;
import com.food.mall.square.infrastructure.out.jpa.mapper.ICategoryMapper;
import com.food.mall.square.infrastructure.out.jpa.repository.ICategoryRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class CategoryJpaAdapter implements ICategoryPersistencePort {

    private static final String CATEGORY_NOT_FOUND = "Categoría no existe o no es válida";

    private final ICategoryMapper categoryMapper;
    private final ICategoryRepository categoryRepository;

    @Override
    public CategoryModel getCategoryByName(String name) {
        CategoryEntity categoryEntity = categoryRepository.findByName(name)
                .orElseThrow(() -> new CategoryNotFoundException(CATEGORY_NOT_FOUND));
        return categoryMapper.toModel(categoryEntity);
    }
}
