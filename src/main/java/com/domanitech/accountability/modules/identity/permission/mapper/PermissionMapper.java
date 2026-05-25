package com.domanitech.accountability.modules.identity.permission.mapper;

import com.domanitech.accountability.modules.identity.permission.entity.PermissionEntity;
import com.domanitech.accountability.modules.identity.permission.response.PermissionResponse;

public class PermissionMapper {


    public static PermissionResponse toResponse(PermissionEntity entity) {
        return PermissionResponse.builder()
                .id(entity.getId())
                .module(entity.getModule())
                .resource(entity.getResource())
                .action(entity.getAction())
                .build();
    }
}
