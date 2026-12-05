package com.food.mall.square.domain.security;

import com.food.mall.square.domain.model.Role;

public class SecurityRoleService {

    public boolean isOwner(Role role) {
        return role.equals(Role.OWNER);
    }

}
