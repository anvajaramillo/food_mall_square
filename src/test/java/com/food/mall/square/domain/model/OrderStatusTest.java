package com.food.mall.square.domain.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderStatusTest {

    // ---------- Transitions ----------

    @Test
    void allowedTransitionsShouldNotBeModifiable() {
        Set<OrderStatus> transitions = OrderStatus.PENDING.allowedTransitions();

        assertThrows(UnsupportedOperationException.class, () -> transitions.add(OrderStatus.DELIVERED));
    }

    @ParameterizedTest
    @CsvSource({
            "PENDING, IN_PREPARATION",
            "PENDING, CANCELLED",
            "IN_PREPARATION, READY",
            "READY, DELIVERED"
    })
    void canTransitionToShouldAllowFlowTransitions(OrderStatus from, OrderStatus to) {
        assertTrue(from.canTransitionTo(to));
    }

    @ParameterizedTest
    @CsvSource({
            "PENDING, READY",
            "PENDING, DELIVERED",
            "PENDING, PENDING",
            "IN_PREPARATION, CANCELLED",
            "IN_PREPARATION, PENDING",
            "READY, CANCELLED",
            "READY, IN_PREPARATION",
            "DELIVERED, READY",
            "DELIVERED, CANCELLED",
            "CANCELLED, PENDING"
    })
    void canTransitionToShouldRejectTransitionsOutsideTheFlow(OrderStatus from, OrderStatus to) {
        assertFalse(from.canTransitionTo(to));
    }

    @ParameterizedTest
    @EnumSource(OrderStatus.class)
    void finalStatusesCannotTransitionToAnyStatus(OrderStatus target) {
        assertFalse(OrderStatus.DELIVERED.canTransitionTo(target));
        assertFalse(OrderStatus.CANCELLED.canTransitionTo(target));
    }

    // ---------- Final / in progress ----------

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"DELIVERED", "CANCELLED"})
    void deliveredAndCancelledShouldBeFinalAndNotInProgress(OrderStatus status) {
        assertTrue(status.isFinal());
        assertFalse(status.isInProgress());
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"PENDING", "IN_PREPARATION", "READY"})
    void pendingInPreparationAndReadyShouldBeInProgress(OrderStatus status) {
        assertTrue(status.isInProgress());
        assertFalse(status.isFinal());
    }

    // ---------- Keys ----------

    @ParameterizedTest
    @CsvSource({
            "PENDING, PENDIENTE",
            "IN_PREPARATION, EN_PREPARACION",
            "READY, LISTO",
            "DELIVERED, ENTREGADO",
            "CANCELLED, CANCELADO"
    })
    void keyShouldBeTheSpanishNameStoredInTheDatabase(OrderStatus status, String key) {
        assertEquals(key, status.getKey());
        assertEquals(status, OrderStatus.fromKey(key));
    }

    @Test
    void fromKeyShouldIgnoreCase() {
        assertEquals(OrderStatus.IN_PREPARATION, OrderStatus.fromKey("en_preparacion"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"PENDING", "DESCONOCIDO", ""})
    void fromKeyShouldThrowWhenKeyIsUnknown(String key) {
        // "PENDING" is the enum name, not its key: only the Spanish key stored in the DB is valid
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> OrderStatus.fromKey(key));

        assertEquals("Estado de pedido desconocido: " + key, exception.getMessage());
    }
}