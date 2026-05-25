package com.domanitech.accountability.modules.reviews.verification.response;

import java.time.Instant;
import java.util.UUID;

public record DocumentVerificationResponse(
        UUID id,
        UUID reviewId,
        UUID documentId,
        String documentFileName,
        VerifiedByUser verifiedBy,
        Instant verifiedAt
) {
    public record VerifiedByUser(UUID id, String username, String email) {}
}
