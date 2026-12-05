package com.food.mall.square.domain.security;

import com.food.mall.square.domain.model.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecurityRoleServiceTest {

    private final SecurityRoleService securityRoleService = new SecurityRoleService();

    @Test
    void isOwnerShouldReturnTrueWhenRoleIsOwner() {
        assertTrue(securityRoleService.isOwner(Role.OWNER));
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, mode = EnumSource.Mode.EXCLUDE, names = "OWNER")
    void isOwnerShouldReturnFalseWhenRoleIsNotOwner(Role role) {
        assertFalse(securityRoleService.isOwner(role));
    }
}