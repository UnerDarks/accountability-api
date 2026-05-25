package com.domanitech.accountability.modules.expense.attachments.mapper;

import com.domanitech.accountability.modules.expense.attachments.entity.AttachmentEntity;
import com.domanitech.accountability.modules.expense.attachments.response.AttachmentResponse;

public class AttachmentMapper {

    public static AttachmentResponse toResponse(AttachmentEntity entity) {
        return AttachmentResponse.builder()
                .id(entity.getId())
                .expenseId(entity.getExpense().getId())
                .type(entity.getType())
                .fileUrl(entity.getFileUrl())
                .fileName(entity.getFileName())
                .contentType(entity.getContentType())
                .fileSize(entity.getFileSize())
                .createdBy(entity.getCreatedBy())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .deletedAt(entity.getDeletedAt())
                .build();

    }
}
