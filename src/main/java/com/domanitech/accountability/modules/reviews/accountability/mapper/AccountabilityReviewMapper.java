package com.domanitech.accountability.modules.reviews.accountability.mapper;


import com.domanitech.accountability.modules.reviews.accountability.entity.AccountabilityReviewEntity;
import com.domanitech.accountability.modules.reviews.accountability.response.AccountabilityReviewResponse;

public class AccountabilityReviewMapper {

    public static AccountabilityReviewResponse toResponse(AccountabilityReviewEntity entity) {
        return AccountabilityReviewResponse.builder()
                .id(entity.getId())
                .accountabilityId(entity.getAccountability().getId())
                .reviewerId(entity.getReviewer() != null ? entity.getReviewer().getId() : null)
                .status(entity.getStatus())
                .comment(entity.getComment())
                .createdBy(entity.getCreatedBy())
                .startedAt(entity.getStartedAt())
                .finishedAt(entity.getFinishedAt())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .deletedAt(entity.getDeletedAt())
                .build();
    }
}
