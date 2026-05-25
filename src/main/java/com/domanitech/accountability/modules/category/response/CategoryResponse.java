package com.domanitech.accountability.modules.category.response;

import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record CategoryResponse(
        UUID    id,
        String  name,
        String  description,
        boolean isActive,
        Instant createdAt,
        Instant updatedAt
) {}
