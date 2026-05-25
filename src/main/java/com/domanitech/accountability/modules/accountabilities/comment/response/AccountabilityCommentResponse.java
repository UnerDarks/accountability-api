package com.domanitech.accountability.modules.accountabilities.comment.response;

import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record AccountabilityCommentResponse(
        UUID id,
        UUID authorId,
        String authorName,
        /** "Sistema" | "Usuário" | "Revisor" | "Aprovador" */
        String authorRole,
        String content,
        Instant createdAt
) {}
