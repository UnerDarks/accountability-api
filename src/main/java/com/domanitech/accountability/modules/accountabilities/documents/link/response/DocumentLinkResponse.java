package com.domanitech.accountability.modules.accountabilities.documents.link.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record DocumentLinkResponse(
        UUID id,
        DocumentSummary notaFiscal,
        DocumentSummary receipt,
        String note,
        UUID createdBy,
        Instant createdAt
) {
    public record DocumentSummary(
            UUID id,
            String fileName,
            String folderName,
            String documentNumber,
            BigDecimal amount
    ) {}
}
