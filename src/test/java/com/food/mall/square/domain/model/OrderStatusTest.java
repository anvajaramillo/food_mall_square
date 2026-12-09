package com.food.mall.square.domain.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

import static com.food.mall.square.domain.model.OrderStatus.CANCELLED;
import static com.food.mall.square.domain.model.OrderStatus.DELIVERED;
import static com.food.mall.square.domain.model.OrderStatus.IN_PREPARATION;
import static com.food.mall.square.domain.model.OrderStatus.PENDING;
import static com.food.mall.square.domain.model.OrderStatus.READY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class OrderStatusTest {

    private static final String UNKNOWN_STATUS_MESSAGE = "Estado de pedido desconocido: ";

    // ---------- Test data ----------

    static Stream<Arguments> flowTransitions() {
        return Stream.of(
                arguments(PENDING, IN_PREPARATION),
                arguments(PENDING, CANCELLED),
                arguments(IN_PREPARATION, READY),
                arguments(READY, DELIVERED)
        );
    }

    static Stream<Arguments> transitionsOutsideTheFlow() {
        return Stream.of(
                arguments(PENDING, READY),
                arguments(PENDING, DELIVERED),
                arguments(PENDING, PENDING),
                arguments(IN_PREPARATION, CANCELLED),
                arguments(IN_PREPARATION, PENDING),
                arguments(READY, CANCELLED),
                arguments(READY, IN_PREPARATION),
                arguments(DELIVERED, READY),
                arguments(DELIVERED, CANCELLED),
                arguments(CANCELLED, PENDING)
        );
    }

    static Stream<OrderStatus> finalStatuses() {
        return Stream.of(DELIVERED, CANCELLED);
    }

    static Stream<OrderStatus> inProgressStatuses() {
        return Stream.of(PENDING, IN_PREPARATION, READY);
    }

    // ---------- Transitions ----------

    @Test
    void allowedTransitionsShouldNotBeModifiable() {
        Set<OrderStatus> transitions = PENDING.allowedTransitions();

        assertThrows(UnsupportedOperationException.class, () -> transitions.add(DELIVERED));
    }

    @ParameterizedTest
    @MethodSource("flowTransitions")
    void canTransitionToShouldAllowFlowTransitions(OrderStatus from, OrderStatus to) {
        assertTrue(from.canTransitionTo(to));
    }

    @ParameterizedTest
    @MethodSource("transitionsOutsideTheFlow")
    void canTransitionToShouldRejectTransitionsOutsideTheFlow(OrderStatus from, OrderStatus to) {
        assertFalse(from.canTransitionTo(to));
    }

    @ParameterizedTest
    @EnumSource(OrderStatus.class)
    void finalStatusesCannotTransitionToAnyStatus(OrderStatus target) {
        assertFalse(DELIVERED.canTransitionTo(target));
        assertFalse(CANCELLED.canTransitionTo(target));
    }

    // ---------- Final / in progress ----------

    @ParameterizedTest
    @MethodSource("finalStatuses")
    void deliveredAndCancelledShouldBeFinalAndNotInProgress(OrderStatus status) {
        assertTrue(status.isFinal());
        assertFalse(status.isInProgress());
    }

    @ParameterizedTest
    @MethodSource("inProgressStatuses")
    void pendingInPreparationAndReadyShouldBeInProgress(OrderStatus status) {
        assertTrue(status.isInProgress());
        assertFalse(status.isFinal());
    }

    // ---------- Keys ----------

    @ParameterizedTest
    @EnumSource(OrderStatus.class)
    void fromKeyShouldReturnTheStatusOfItsKey(OrderStatus status) {
        assertEquals(status, OrderStatus.fromKey(status.getKey()));
    }

    @ParameterizedTest
    @EnumSource(OrderStatus.class)
    void fromKeyShouldIgnoreCase(OrderStatus status) {
        String lowerCaseKey = status.getKey().toLowerCase(Locale.ROOT);

        assertEquals(status, OrderStatus.fromKey(lowerCaseKey));
    }

    // the constant name (e.g. PENDING) is not its key: only the Spanish key stored in the DB is valid
    @ParameterizedTest
    @EnumSource(OrderStatus.class)
    void fromKeyShouldThrowWhenUsingTheConstantName(OrderStatus status) {
        String constantName = status.name();

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> OrderStatus.fromKey(constantName));

        assertEquals(UNKNOWN_STATUS_MESSAGE + constantName, exception.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"DESCONOCIDO", ""})
    void fromKeyShouldThrowWhenKeyIsUnknown(String key) {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> OrderStatus.fromKey(key));

        assertEquals(UNKNOWN_STATUS_MESSAGE + key, exception.getMessage());
    }
}