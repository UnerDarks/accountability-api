package com.domanitech.accountability.modules.reviews.expense.response;

import com.domanitech.accountability.modules.reviews.expense.enums.ExpenseReviewStatus;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record ExpenseReviewResponse(
        UUID id,
        UUID expenseId,
        UUID reviewId,
        UUID reviewerId,
        ExpenseReviewStatus status,
        String comment,
        boolean requiresDocumentFix,
        Instant reviewedAt,
        Instant createdAt,
        Instant updatedAt,
        Instant deletedAt
) {
}
