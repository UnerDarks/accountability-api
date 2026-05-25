package com.domanitech.accountability.modules.help.response;

import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record HelpArticleResponse(
        UUID id,
        String title,
        String content,
        String category,
        boolean published,
        int displayOrder,
        Instant createdAt,
        Instant updatedAt
) {}
