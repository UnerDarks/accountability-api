package com.domanitech.accountability.modules.identity.user.response;

import lombok.Builder;

import java.util.UUID;

@Builder
public record UserRoleResponse (
        UUID roleId,
        String roleName
        ) {
}
