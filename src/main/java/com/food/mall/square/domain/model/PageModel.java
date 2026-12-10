package com.food.mall.square.domain.model;

import lombok.Getter;

import java.util.List;

@Getter
public class PageModel<T> {

    private final List<T> content;
    private final int page;
    private final int size;
    private final int numberOfElements;
    private final boolean first;
    private final boolean last;

    private PageModel(List<T> content, int page, int size, boolean hasNext) {
        this.content = List.copyOf(content);
        this.page = page;
        this.size = size;
        this.numberOfElements = this.content.size();
        this.first = page == 1;
        this.last = !hasNext;
    }

    // Pagination info is computed here from the page content and whether a next page exists
    public static <T> PageModel<T> of(List<T> content, int page, int size, boolean hasNext) {
        return new PageModel<>(content, page, size, hasNext);
    }
}