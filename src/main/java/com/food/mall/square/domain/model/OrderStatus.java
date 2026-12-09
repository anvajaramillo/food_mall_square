package com.food.mall.square.domain.model;

import lombok.Getter;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public enum OrderStatus {
    PENDING("PENDIENTE"),
    IN_PREPARATION("EN_PREPARACION"),
    READY("LISTO"),
    DELIVERED("ENTREGADO"),
    CANCELLED("CANCELADO");


    // Built once when the class is loaded.
    // The static block runs after all constants exist, so forward references are not a problem.
    public static final Set<OrderStatus> IN_PROGRESS_STATUSES = Collections.unmodifiableSet(EnumSet.of(PENDING, IN_PREPARATION, READY));
    public static final Set<OrderStatus> FINAL_STATUSES = Collections.unmodifiableSet(EnumSet.of(IN_PREPARATION, READY));
    private static final Map<OrderStatus, Set<OrderStatus>> TRANSITIONS = new EnumMap<>(OrderStatus.class);

    static {
        TRANSITIONS.put(PENDING, Collections.unmodifiableSet(EnumSet.of(IN_PREPARATION, CANCELLED)));
        TRANSITIONS.put(IN_PREPARATION, Collections.unmodifiableSet(EnumSet.of(READY)));
        TRANSITIONS.put(READY, Collections.unmodifiableSet(EnumSet.of(DELIVERED)));
        TRANSITIONS.put(DELIVERED, Collections.emptySet());
        TRANSITIONS.put(CANCELLED, Collections.emptySet());
    }

    @Getter
    private final String key;

    OrderStatus(String key) {
        this.key = key;
    }

    public Set<OrderStatus> allowedTransitions() {
        return TRANSITIONS.get(this);
    }

    public boolean canTransitionTo(OrderStatus target) {
        return allowedTransitions().contains(target);
    }

    // A final status has no outgoing transitions
    public boolean isFinal() {
        return FINAL_STATUSES.contains(this);
    }

    // PENDING, IN_PREPARATION or READY: a client with an order in progress cannot place another one
    public boolean isInProgress() {
        return IN_PROGRESS_STATUSES.contains(this);
    }

    public static OrderStatus fromKey(String key) {
        for (OrderStatus status : values()) {
            if (status.key.equalsIgnoreCase(key)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Estado de pedido desconocido: " + key);
    }
}