package com.domanitech.accountability.modules.reviews.flag.mapper;

import com.domanitech.accountability.modules.reviews.flag.entity.ExpenseFlagEntity;
import com.domanitech.accountability.modules.reviews.flag.response.ExpenseFlagResponse;

public class ExpenseFlagMapper {

    public static ExpenseFlagResponse toResponse(ExpenseFlagEntity entity) {
        return new ExpenseFlagResponse(
                entity.getId(),
                entity.getExpense().getId(),
                entity.getType(),
                entity.getSeverity(),
                entity.getDescription(),
                entity.getCreatedBy(),
                entity.getCreatedAt()
        );
    }
}
