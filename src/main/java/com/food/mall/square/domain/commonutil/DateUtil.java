package com.food.mall.square.domain.commonutil;

import java.time.Clock;
import java.time.LocalDateTime;

public class DateUtil {

    private final Clock clock;

    public DateUtil(Clock clock) {
        this.clock = clock;
    }

    // Current date and time in the zone of the injected clock
    public LocalDateTime now() {
        return LocalDateTime.now(clock);
    }
}