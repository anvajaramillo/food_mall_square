package com.food.mall.square.domain.model;

import lombok.Getter;

public enum Role {
    ADMINISTRATOR("ADMINISTRADOR"),
    OWNER("PROPIETARIO"),
    EMPLOYEE("EMPLEADO"),
    CLIENT("CLIENTE");

    @Getter
    private final String key;

    Role(String key) {
        this.key = key;
    }

    public static Role fromKey(String key) {
        for (Role role : values()) {
            if (role.key.equalsIgnoreCase(key)) {
                return role;
            }
        }
        throw new IllegalArgumentException("Rol desconocido: " + key);
    }
}
