package com.domanitech.accountability.modules.reviews.note.response;

import java.time.Instant;
import java.util.UUID;

public record ReviewNoteResponse(
        UUID id,
        UUID reviewId,
        String content,
        AuthorSummary author,
        Instant createdAt,
        Instant updatedAt
) {
    /** Projeção segura do autor — nunca expõe senha ou tokens. */
    public record AuthorSummary(UUID id, String username, String email) {}
}
