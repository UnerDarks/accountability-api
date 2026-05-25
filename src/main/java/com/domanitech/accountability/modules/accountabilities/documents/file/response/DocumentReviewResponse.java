package com.domanitech.accountability.modules.accountabilities.documents.file.response;

import com.domanitech.accountability.modules.accountabilities.documents.file.enums.AccountabilityDocumentStatus;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.AccountabilityDocumentType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Resposta enriquecida usada na tela de revisão do analista.
 * Inclui dados OCR e contagem de flags abertas.
 */
public record DocumentReviewResponse(
        UUID id,
        UUID folderId,
        String folderName,
        AccountabilityDocumentType documentType,
        AccountabilityDocumentStatus status,
        String fileName,
        String fileUrl,
        String contentType,
        Long fileSize,
        UUID createdBy,
        Instant createdAt,
        boolean hasDocument,
        OcrSummary ocr,
        long openFlagsCount
) {
    /** Dados extraídos pelo OCR — null enquanto o processamento não terminou */
    public record OcrSummary(
            String supplierName,
            String supplierCnpj,
            String documentNumber,
            LocalDate documentDate,
            BigDecimal totalAmount,
            BigDecimal netAmount
    ) {}
}
