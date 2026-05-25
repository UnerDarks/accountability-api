package com.domanitech.accountability.modules.identity.role.response;

import lombok.Builder;

import java.util.UUID;

@Builder
public record RoleResponse (
        UUID id,
        String name,
        String description
) {
}
