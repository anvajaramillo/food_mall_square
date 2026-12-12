package com.food.mall.square.infrastructure.out.webclient.mapper;

import com.food.mall.square.domain.model.OrderStatus;
import com.food.mall.square.domain.model.TraceModel;
import com.food.mall.square.domain.model.builder.TraceModelTestBuilder;
import com.food.mall.square.infrastructure.out.webclient.dto.request.TraceClientRequestDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mapstruct.factory.Mappers;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ITraceClientMapperTest {

    // fixed format expected by food_mall_traceability: always 9 decimals, offset and zone
    private static final String INIT_AT_TEXT = "2026-12-09T13:00:15.000000000-05:00[America/Bogota]";
    private static final String END_AT_TEXT = "2026-12-09T13:45:30.000000000-05:00[America/Bogota]";
    private static final LocalDateTime WITH_NANOS = LocalDateTime.of(2026, 12, 9, 7, 5, 3, 120_000_000);
    private static final String WITH_NANOS_TEXT = "2026-12-09T07:05:03.120000000-05:00[America/Bogota]";

    private final ITraceClientMapper traceMapper = Mappers.getMapper(ITraceClientMapper.class);

    @Test
    void toRequestShouldMapEveryFieldOfTheTrace() {
        TraceModel trace = TraceModelTestBuilder.aDeliveredTrace().build();

        TraceClientRequestDto request = traceMapper.toRequest(trace);

        assertThat(request).usingRecursiveComparison()
                .isEqualTo(new TraceClientRequestDto(
                        trace.getOrderId(),
                        trace.getRestaurantId(),
                        trace.getClientId(),
                        trace.getOwnerId(),
                        trace.getEmployeeId(),
                        OrderStatus.DELIVERED.getKey(),
                        INIT_AT_TEXT,
                        END_AT_TEXT));
    }

    @Test
    void toRequestShouldKeepNullsForAnOrderWithoutChefNorEndDate() {
        TraceClientRequestDto request = traceMapper.toRequest(TraceModelTestBuilder.aTrace().build());

        assertNull(request.employeeId());
        assertNull(request.endAt());
        assertEquals(INIT_AT_TEXT, request.initAt());
    }

    // the English constant name, never the Spanish key stored in the square database
    @ParameterizedTest
    @EnumSource(OrderStatus.class)
    void toRequestShouldSendTheStatusName(OrderStatus status) {
        TraceClientRequestDto request = traceMapper.toRequest(TraceModelTestBuilder.aTrace().withStatus(status.getKey()).build());

        assertEquals(status.getKey(), request.status());
    }

    @Test
    void toTraceDateShouldAlwaysWriteNineDecimals() {
        assertEquals(WITH_NANOS_TEXT, traceMapper.toTraceDate(WITH_NANOS));
        // same length with or without fraction of a second: the dates are DynamoDB sort keys
        assertEquals(INIT_AT_TEXT.length(), traceMapper.toTraceDate(WITH_NANOS).length());
    }

    @Test
    void toTraceDateShouldReturnNullForNull() {
        assertNull(traceMapper.toTraceDate(null));
    }

    @Test
    void toRequestShouldReturnNullForNullTrace() {
        assertNull(traceMapper.toRequest(null));
    }
}
