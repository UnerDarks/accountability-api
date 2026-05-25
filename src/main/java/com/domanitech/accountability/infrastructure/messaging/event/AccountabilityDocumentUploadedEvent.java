package com.domanitech.accountability.infrastructure.messaging.event;

import com.domanitech.accountability.modules.accountabilities.documents.file.enums.AccountabilityDocumentType;
import lombok.Builder;

import java.util.UUID;

/**
 * Evento publicado quando um AccountabilityDocument é enviado para uma pasta.
 * Disparado pelo AccountabilityDocumentService após persistir o documento.
 */
@Builder
public record AccountabilityDocumentUploadedEvent(
        UUID documentId,
        String filePath,
        String contentType,
        AccountabilityDocumentType documentType
) {}
