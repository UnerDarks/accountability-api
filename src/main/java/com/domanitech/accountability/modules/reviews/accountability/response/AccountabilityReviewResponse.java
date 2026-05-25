package com.domanitech.accountability.modules.reviews.accountability.response;

import com.domanitech.accountability.modules.reviews.accountability.enums.AccountabilityReviewStatus;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record AccountabilityReviewResponse(
        UUID id,
        UUID accountabilityId,
        UUID reviewerId,
        AccountabilityReviewStatus status,
        String comment,
        UUID createdBy,
        Instant startedAt,
        Instant finishedAt,
        Instant createdAt,
        Instant updatedAt,
        Instant deletedAt
) {
}
