package com.domanitech.accountability.modules.reviews.expense.mapper;

import com.domanitech.accountability.modules.reviews.expense.entity.ExpenseReviewEntity;
import com.domanitech.accountability.modules.reviews.expense.response.ExpenseReviewResponse;

public class ExpenseReviewMapper {

    public static ExpenseReviewResponse toResponse(ExpenseReviewEntity entity) {
        return ExpenseReviewResponse.builder()
                .id(entity.getId())
                .expenseId(entity.getExpense().getId())
                .reviewId(entity.getReview().getId())
                .reviewerId(entity.getReviewer() != null ? entity.getReviewer().getId() : null)
                .status(entity.getStatus())
                .comment(entity.getComment())
                .requiresDocumentFix(entity.isRequiresDocumentFix())
                .reviewedAt(entity.getReviewedAt())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .deletedAt(entity.getDeletedAt())
                .build();
    }
}
