package com.domanitech.accountability.modules.identity.permission.response;

import lombok.Builder;

import java.util.UUID;

@Builder
public record PermissionResponse (
        UUID id,
        String module,
        String resource,
        String action
) {
}
