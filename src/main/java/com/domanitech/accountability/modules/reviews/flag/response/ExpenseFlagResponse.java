package com.domanitech.accountability.modules.reviews.flag.response;

import com.domanitech.accountability.modules.reviews.flag.enums.FlagSeverity;
import com.domanitech.accountability.modules.reviews.flag.enums.FlagType;

import java.time.Instant;
import java.util.UUID;

public record ExpenseFlagResponse(
        UUID id,
        UUID expenseId,
        FlagType type,
        FlagSeverity severity,
        String description,
        UUID createdBy,
        Instant createdAt
) {
}
