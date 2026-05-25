package com.domanitech.accountability.modules.accountabilities.reconciliation.response;

import com.domanitech.accountability.modules.accountabilities.documents.file.enums.AccountabilityDocumentStatus;
import com.domanitech.accountability.modules.accountabilities.reconciliation.enums.DiscrepancyType;
import com.domanitech.accountability.modules.accountabilities.reconciliation.enums.ReconciliationStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Representa um par (ou item individual sem par) da conciliação NF ↔ Comprovante.
 *
 * @param status       Status da conciliação deste par.
 * @param nf           Resumo da nota fiscal — null quando status = UNMATCHED_RECEIPT.
 * @param receipt      Resumo do comprovante — null quando status = UNMATCHED_NF.
 * @param discrepancies Lista de discrepâncias encontradas no par (vazia quando MATCHED).
 * @param nfAmount     Valor total da NF (null se ausente).
 * @param receiptAmount Valor total do comprovante (null se ausente).
 * @param difference   Diferença absoluta entre NF e comprovante (null se um dos dois ausente).
 */
public record ReconciliationItemResponse(
        ReconciliationStatus status,
        DocumentSummary nf,
        DocumentSummary receipt,
        List<DiscrepancyType> discrepancies,
        BigDecimal nfAmount,
        BigDecimal receiptAmount,
        BigDecimal difference
) {
    /**
     * Projeção enxuta de um documento e seus dados OCR.
     */
    public record DocumentSummary(
            UUID id,
            UUID folderId,
            String folderName,
            String fileName,
            String fileUrl,
            AccountabilityDocumentStatus status,
            // Dados OCR
            String supplierName,
            String supplierCnpj,
            String documentNumber,
            LocalDate documentDate,
            BigDecimal totalAmount,
            BigDecimal netAmount
    ) {}
}
