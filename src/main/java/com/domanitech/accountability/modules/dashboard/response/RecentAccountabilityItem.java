package com.domanitech.accountability.modules.dashboard.response;

import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Builder
public record RecentAccountabilityItem(
        UUID id,
        String code,
        String title,
        String status,
        String type,
        BigDecimal totalAmount,
        Instant updatedAt
) {}
