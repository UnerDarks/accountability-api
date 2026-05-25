package com.domanitech.accountability.modules.reviews.review.mapper;

import com.domanitech.accountability.modules.reviews.accountability.entity.AccountabilityReviewEntity;
import com.domanitech.accountability.modules.reviews.review.response.ReviewResponse;

public class ReviewMapper {

    public static ReviewResponse toResponse(AccountabilityReviewEntity entity) {

        return new ReviewResponse(
                entity.getId(),
                entity.getAccountability().getId(),
                entity.getReviewer() != null ? entity.getReviewer().getId() : null,
                entity.getStatus(),
                entity.getStartedAt(),
                entity.getFinishedAt()
        );
    }

}