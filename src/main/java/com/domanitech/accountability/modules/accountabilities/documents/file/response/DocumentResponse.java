package com.domanitech.accountability.modules.accountabilities.documents.file.response;

import com.domanitech.accountability.modules.accountabilities.documents.file.enums.AccountabilityDocumentStatus;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.AccountabilityDocumentType;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record DocumentResponse(
        UUID                         id,
        UUID                         folderId,
        AccountabilityDocumentType   documentType,
        AccountabilityDocumentStatus status,
        String                       fileUrl,
        String                       fileName,
        String                       contentType,
        Long                         fileSize,
        UUID                         createdBy,
        Instant                      createdAt,
        boolean                      hasDocument
) {}
