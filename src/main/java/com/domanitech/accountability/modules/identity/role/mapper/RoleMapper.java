package com.domanitech.accountability.modules.identity.role.mapper;

import com.domanitech.accountability.modules.identity.role.entity.RoleEntity;
import com.domanitech.accountability.modules.identity.role.response.RoleResponse;

public class RoleMapper {

    public static RoleResponse toResponse (RoleEntity entity) {
        return RoleResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .description(entity.getDescription())
                .build();
    }
}
