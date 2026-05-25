package com.domanitech.accountability.modules.expense.item.mapper;

import com.domanitech.accountability.modules.accountabilities.core.entity.AccountabilityEntity;
import com.domanitech.accountability.modules.category.entity.CategoryEntity;
import com.domanitech.accountability.modules.expense.item.entity.ExpenseEntity;
import com.domanitech.accountability.modules.expense.item.enums.ExpenseStatus;
import com.domanitech.accountability.modules.expense.item.request.CreateExpenseRequest;
import com.domanitech.accountability.modules.expense.item.request.UpdateExpenseRequest;
import com.domanitech.accountability.modules.expense.item.response.ExpenseResponse;

public final class ExpenseMapper {

    private ExpenseMapper() {}

    public static ExpenseEntity toEntity(
            AccountabilityEntity accountability,
            CategoryEntity category,
            CreateExpenseRequest request
    ) {
        return ExpenseEntity.builder()
                .accountability(accountability)
                .category(category)
                .description(request.description())
                .status(ExpenseStatus.PENDING)
                .isActive(true)
                .build();
    }

    public static ExpenseResponse toResponse(ExpenseEntity entity) {
        return ExpenseResponse.builder()
                .id(entity.getId())
                .accountabilityId(entity.getAccountability().getId())
                .categoryId(entity.getCategory().getId())
                .description(entity.getDescription())
                .status(entity.getStatus())
                .amount(entity.getAmount())
                .isActive(entity.isActive())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .deletedAt(entity.getDeletedAt())
                .build();
    }

    public static void updateEntity(
            CategoryEntity category,
            ExpenseEntity entity,
            UpdateExpenseRequest req
    ) {
        entity.setCategory(category);
        entity.setDescription(req.description());
    }
}
