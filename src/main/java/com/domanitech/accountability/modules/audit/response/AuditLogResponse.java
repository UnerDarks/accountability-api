package com.domanitech.accountability.modules.audit.response;

import com.domanitech.accountability.modules.audit.enums.AuditAction;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record AuditLogResponse(
        UUID id,
        String actorUsername,
        AuditAction action,
        String entityType,
        String entityId,
        String description,
        Instant createdAt
) {}
