package com.food.mall.square.domain.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PageModelTest {

    private static final int PAGE = 2;
    private static final int PAGE_SIZE = 10;
    private static final List<String> CONTENT = List.of("Ajiaco", "Bandeja paisa");

    @Test
    void ofShouldKeepContentPageAndSizeAndCountElements() {
        PageModel<String> result = PageModel.of(CONTENT, PAGE, PAGE_SIZE, true);

        assertEquals(CONTENT, result.getContent());
        assertEquals(PAGE, result.getPage());
        assertEquals(PAGE_SIZE, result.getSize());
        assertEquals(CONTENT.size(), result.getNumberOfElements());
    }

    @ParameterizedTest
    @CsvSource({"1, true", "2, false", "5, false"})
    void ofShouldMarkFirstOnlyWhenPageIsOne(int page, boolean expectedFirst) {
        PageModel<String> result = PageModel.of(CONTENT, page, PAGE_SIZE, true);

        assertEquals(expectedFirst, result.isFirst());
    }

    @ParameterizedTest
    @CsvSource({"true, false", "false, true"})
    void ofShouldMarkLastWhenThereIsNoNextPage(boolean hasNext, boolean expectedLast) {
        PageModel<String> result = PageModel.of(CONTENT, PAGE, PAGE_SIZE, hasNext);

        assertEquals(expectedLast, result.isLast());
    }

    @Test
    void ofShouldBuildEmptyLastPageWhenPageHasNoData() {
        PageModel<String> result = PageModel.of(List.of(), 100, PAGE_SIZE, false);

        assertTrue(result.getContent().isEmpty());
        assertEquals(0, result.getNumberOfElements());
        assertFalse(result.isFirst());
        assertTrue(result.isLast());
    }

    @Test
    void ofShouldCopyContentSoLaterChangesDoNotAffectThePage() {
        List<String> mutableContent = new ArrayList<>(CONTENT);

        PageModel<String> result = PageModel.of(mutableContent, PAGE, PAGE_SIZE, false);
        mutableContent.add("Sancocho");

        assertEquals(CONTENT.size(), result.getContent().size());
        var content = result.getContent();
        assertThrows(UnsupportedOperationException.class, () -> content.add("Sancocho"));
    }
}