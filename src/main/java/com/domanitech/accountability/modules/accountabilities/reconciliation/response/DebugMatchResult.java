package com.domanitech.accountability.modules.accountabilities.reconciliation.response;

import com.domanitech.accountability.modules.accountabilities.documents.file.enums.AccountabilityDocumentStatus;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.AccountabilityDocumentType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Resultado detalhado de matching para um único documento — usado no endpoint de debug.
 */
public record DebugMatchResult(

        UUID documentId,
        String fileName,
        AccountabilityDocumentType documentType,
        AccountabilityDocumentStatus status,

        // ── OCR extraído ──────────────────────────────────────────────────────
        String ocrNumber,           // raw, ex: "NF-001234"
        String ocrNumberNormalized, // normalizado, ex: "1234"
        BigDecimal ocrAmount,
        LocalDate  ocrDate,

        // ── Resultado do matching ─────────────────────────────────────────────
        String matchTier,           // TIER1_NUMBER | TIER2_AMOUNT_DATE | NO_MATCH | NO_OCR | SKIPPED
        boolean hasDocumentBefore,
        boolean hasDocumentAfter,

        // ── Contexto do relatório ─────────────────────────────────────────────
        int reportRowsTotal
) {}
