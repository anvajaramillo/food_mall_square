package com.food.mall.square.application.mapper;

import com.food.mall.square.application.dto.response.PageResponseDto;
import com.food.mall.square.domain.model.PageModel;

import java.util.List;
import java.util.function.Function;

public interface IPageDtoMapper {

    // Copies the pagination info computed in the domain and maps only the content
    default <T, R> PageResponseDto<R> toPageResponse(PageModel<T> page, Function<List<T>, List<R>> contentMapper) {
        return new PageResponseDto<>(
                contentMapper.apply(page.getContent()),
                page.getPage(),
                page.getSize(),
                page.getNumberOfElements(),
                page.isFirst(),
                page.isLast());
    }
}