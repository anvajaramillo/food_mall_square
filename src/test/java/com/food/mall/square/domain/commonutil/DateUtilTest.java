package com.food.mall.square.domain.commonutil;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DateUtilTest {

    private static final Instant INSTANT = Instant.parse("2026-12-09T18:00:15Z");

    @Test
    void nowShouldReturnTheCurrentDateTimeOfTheClock() {
        DateUtil dateUtil = new DateUtil(Clock.fixed(INSTANT, ZoneOffset.UTC));

        assertEquals(LocalDateTime.of(2026, 12, 9, 18, 0, 15), dateUtil.now());
    }

    @Test
    void nowShouldUseTheZoneOfTheClock() {
        // same instant, Bogota is UTC-5
        DateUtil dateUtil = new DateUtil(Clock.fixed(INSTANT, ZoneId.of("America/Bogota")));

        assertEquals(LocalDateTime.of(2026, 12, 9, 13, 0, 15), dateUtil.now());
    }
}