package com.domanitech.accountability.modules.accountabilities.documents.folder.response;

import lombok.Builder;
import java.time.Instant;
import java.util.UUID;

@Builder
public record FolderResponse(
    UUID id,
    UUID accountabilityId,
    UUID parentId,
    String name,
    int documentCount,
    int childCount,
    Instant createdAt
) {}
