package com.domanitech.accountability.modules.accountabilities.documents.file.response;

import com.domanitech.accountability.modules.accountabilities.documents.file.enums.DocumentFlagServerty;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.DocumentFlagSource;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.DocumentFlagStatus;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.DocumentFlagType;

import java.time.Instant;
import java.util.UUID;

public record DocumentFlagResponse(
        UUID id,
        UUID documentId,
        DocumentFlagType flagType,
        DocumentFlagStatus flagStatus,
        DocumentFlagSource source,
        DocumentFlagServerty serverty,
        String note,
        String metadata,
        FlagUserSummary flaggedBy,
        boolean resolved,
        Instant resolvedAt,
        FlagUserSummary resolvedBy,
        String resolution,
        Instant createdAt
) {
    /** Projeção segura do usuário — nunca expõe senha, token ou campos sensíveis */
    public record FlagUserSummary(UUID id, String username, String email) {}
}
