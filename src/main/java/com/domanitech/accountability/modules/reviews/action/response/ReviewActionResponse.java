package com.domanitech.accountability.modules.reviews.action.response;

import com.domanitech.accountability.modules.reviews.action.enums.ReviewActionType;

import java.time.Instant;
import java.util.UUID;

public record ReviewActionResponse(
        UUID id,
        UUID accountabilityId,
        ReviewActionType actionType,
        UUID performedBy,
        String comment,
        String metadata,
        Instant createdAt
) {
}
