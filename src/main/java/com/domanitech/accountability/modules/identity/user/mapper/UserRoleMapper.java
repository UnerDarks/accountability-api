package com.domanitech.accountability.modules.identity.user.mapper;

import com.domanitech.accountability.modules.identity.user.entity.UserRoleEntity;
import com.domanitech.accountability.modules.identity.user.response.UserRoleResponse;

public class UserRoleMapper {

    public static UserRoleResponse toResponse(UserRoleEntity entity) {
        return UserRoleResponse.builder()
                .roleId(entity.getRole().getId())
                .roleName(entity.getRole().getName())
                .build();
    }
}
