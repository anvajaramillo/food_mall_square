package com.food.mall.square.infrastructure.out.webclient.mapper;

import com.food.mall.square.domain.model.Role;
import com.food.mall.square.domain.model.UserModel;
import com.food.mall.square.infrastructure.out.webclient.dto.UserClientResponseDto;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface IUserClientMapper {

    UserModel toModel(UserClientResponseDto dto);

    default Role toRole(String role) {
        return role == null ? null : Role.fromKey(role);
    }
}
