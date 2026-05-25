package com.domanitech.accountability.modules.reviews.review.response;

import com.domanitech.accountability.modules.reviews.accountability.enums.AccountabilityReviewStatus;

import java.time.Instant;
import java.util.UUID;

public record ReviewResponse(

        UUID id,
        UUID accountabilityId,
        UUID reviewer,
        AccountabilityReviewStatus status,
        Instant startedAt,
        Instant finishedAt

) {}