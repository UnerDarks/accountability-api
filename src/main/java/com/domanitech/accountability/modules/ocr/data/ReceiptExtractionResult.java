package com.domanitech.accountability.modules.ocr.data;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ReceiptExtractionResult(
        String supplierName,
        String supplierCnpj,
        String documentNumber,
        LocalDate receiptDate,
        BigDecimal totalAmount
) {
}
