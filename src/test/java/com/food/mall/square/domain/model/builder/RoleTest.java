package com.food.mall.square.domain.model.builder;

import com.food.mall.square.domain.model.Role;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RoleTest {

    private static final String UNKNOWN_ROLE_MESSAGE = "Rol desconocido: ";

    @ParameterizedTest
    @EnumSource(Role.class)
    void fromKeyShouldReturnRoleWhenKeyMatches(Role role) {
        assertEquals(role, Role.fromKey(role.getKey()));
    }

    // Users service may send the key in any case
    @ParameterizedTest
    @CsvSource({
            "propietario, OWNER",
            "Propietario, OWNER",
            "administrador, ADMINISTRATOR",
            "empleado, EMPLOYEE",
            "cliente, CLIENT"
    })
    void fromKeyShouldIgnoreCase(String key, Role expected) {
        assertEquals(expected, Role.fromKey(key));
    }

    @ParameterizedTest
    @ValueSource(strings = {"DESCONOCIDO", "OWNER", " PROPIETARIO "})
    void fromKeyShouldThrowWhenKeyIsUnknown(String key) {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> Role.fromKey(key));

        assertEquals(UNKNOWN_ROLE_MESSAGE + key, exception.getMessage());
    }

    @ParameterizedTest
    @NullAndEmptySource
    void fromKeyShouldThrowWhenKeyIsNullOrEmpty(String key) {
        assertThrows(IllegalArgumentException.class, () -> Role.fromKey(key));
    }
}
