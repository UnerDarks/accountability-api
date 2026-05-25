package com.domanitech.accountability.modules.accountabilities.details.response;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record AccountabilityReportDetailsResponse(
        UUID id,
        String excelStatus,
        String supplierName,
        String documentNumber,
        String emissionDate,
        String realizationDate,
        BigDecimal netEmissionValue,
        String reconciliationStatus,
        List<LinkedDocumentSummary> linkedDocuments
) {
    public record LinkedDocumentSummary(
            UUID id,
            String fileName,
            String documentType,
            String supplierName,
            String documentNumber,
            BigDecimal amount
    ) {}
}
