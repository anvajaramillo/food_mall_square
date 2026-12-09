package com.food.mall.square.infrastructure.out.jpa.converter;

import com.food.mall.square.domain.model.OrderStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderStatusConverterTest {

    private final OrderStatusConverter converter = new OrderStatusConverter();

    // ---------- Java -> DB ----------

    @ParameterizedTest
    @EnumSource(OrderStatus.class)
    void convertToDatabaseColumnShouldReturnSpanishKey(OrderStatus status) {
        assertEquals(status.getKey(), converter.convertToDatabaseColumn(status));
    }

    @Test
    void convertToDatabaseColumnShouldReturnNullWhenStatusIsNull() {
        assertNull(converter.convertToDatabaseColumn(null));
    }

    // ---------- DB -> Java ----------

    @ParameterizedTest
    @EnumSource(OrderStatus.class)
    void convertToEntityAttributeShouldReturnStatusFromKey(OrderStatus status) {
        assertEquals(status, converter.convertToEntityAttribute(status.getKey()));
    }

    @Test
    void convertToEntityAttributeShouldReturnNullWhenColumnIsNull() {
        assertNull(converter.convertToEntityAttribute(null));
    }

    // the database stores the Spanish key, never the constant name (e.g. "PENDING")
    @ParameterizedTest
    @EnumSource(OrderStatus.class)
    void convertToEntityAttributeShouldThrowWhenColumnHasConstantName(OrderStatus status) {
        String constantName = status.name();

        assertThrows(IllegalArgumentException.class, () -> converter.convertToEntityAttribute(constantName));
    }

    @ParameterizedTest
    @ValueSource(strings = {"DESCONOCIDO", ""})
    void convertToEntityAttributeShouldThrowWhenKeyIsUnknown(String key) {
        assertThrows(IllegalArgumentException.class, () -> converter.convertToEntityAttribute(key));
    }
}