package com.domanitech.accountability.modules.reviews.action.mapper;

import com.domanitech.accountability.modules.reviews.action.entity.ReviewActionEntity;
import com.domanitech.accountability.modules.reviews.action.response.ReviewActionResponse;

public class ReviewActionMapper {

    public static ReviewActionResponse toResponse(ReviewActionEntity entity) {
        return new ReviewActionResponse(
                entity.getId(),
                entity.getAccountability().getId(),
                entity.getActionType(),
                entity.getPerformedBy().getId(),
                entity.getComment(),
                entity.getMetadata(),
                entity.getCreatedAt()
        );
    }
}
