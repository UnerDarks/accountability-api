package com.domanitech.accountability.modules.identity.user.mapper;

import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.request.UserRequest;
import com.domanitech.accountability.modules.identity.user.response.UserResponse;

import java.util.List;

public class UserMapper {

    public static UserEntity toEntity(UserRequest req) {
        return UserEntity.builder()
                .username(req.username())
                .email(req.email())
                .password(req.password())
                .phone(req.phone())
                .build();
    }

    public static UserResponse toResponse(UserEntity entity, List<String> roles) {
        return new UserResponse(
                entity.getId(),
                entity.getUsername(),
                entity.getEmail(),
                entity.getPhone(),
                roles
        );
    }
}
