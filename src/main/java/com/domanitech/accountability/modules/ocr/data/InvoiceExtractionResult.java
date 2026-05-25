package com.domanitech.accountability.modules.ocr.data;


import java.math.BigDecimal;
import java.time.LocalDate;

public record InvoiceExtractionResult(
        String supplierName,
        String supplierCnpj,
        String invoiceId,
        LocalDate invoiceDate,
        BigDecimal totalAmount,
        BigDecimal netAmount
) {}
