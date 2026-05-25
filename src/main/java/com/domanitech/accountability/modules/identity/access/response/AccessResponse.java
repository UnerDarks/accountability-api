package com.domanitech.accountability.modules.identity.access.response;

import com.domanitech.accountability.modules.identity.access.enums.AccessStatus;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record AccessResponse(
        UUID id,
        String username,
        String email,
        String reason,
        String requestedRole,
        AccessStatus status,
        Instant createdAt
) {
}
