package com.domanitech.accountability.modules.expense.attachments.response;

import com.domanitech.accountability.modules.expense.attachments.enums.AttachmentType;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record AttachmentResponse(
        UUID id,
        UUID expenseId,
        AttachmentType type,
        String fileUrl,
        String fileName,
        String contentType,
        Long fileSize,
        Instant createdAt,
        UUID createdBy,
        Instant updatedAt,
        Instant deletedAt
) {
}
