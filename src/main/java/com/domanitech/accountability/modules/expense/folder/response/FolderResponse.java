package com.domanitech.accountability.modules.expense.folder.response;

import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record FolderResponse(
        UUID id,
        UUID expenseId,
        String name,
        UUID parentId,
        Instant createdAt,
        Instant updatedAt,
        Instant deletedAt
) {}
