package com.domanitech.accountability.modules.expense.folder.mapper;

import com.domanitech.accountability.modules.expense.folder.entity.FolderEntity;
import com.domanitech.accountability.modules.expense.folder.request.CreateFolderRequest;
import com.domanitech.accountability.modules.expense.folder.request.UpdateFolderRequest;
import com.domanitech.accountability.modules.expense.folder.response.FolderResponse;
import com.domanitech.accountability.modules.expense.item.entity.ExpenseEntity;

public final class FolderMapper {

    private FolderMapper() {}

    public static FolderEntity toEntity(
            CreateFolderRequest req,
            ExpenseEntity expense,
            FolderEntity parent
    ) {
        return FolderEntity.builder()
                .expense(expense)
                .name(req.name())
                .parent(parent)
                .build();
    }

    public static FolderResponse toResponse(FolderEntity entity) {
        return FolderResponse.builder()
                .id(entity.getId())
                .expenseId(entity.getExpense().getId())
                .name(entity.getName())
                .parentId(entity.getParent() != null ? entity.getParent().getId() : null)
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .deletedAt(entity.getDeletedAt())
                .build();
    }

    public static void updateEntity(
            FolderEntity entity,
            UpdateFolderRequest req,
            FolderEntity parent
    ) {
        entity.setName(req.name());
        entity.setParent(parent);
    }
}
