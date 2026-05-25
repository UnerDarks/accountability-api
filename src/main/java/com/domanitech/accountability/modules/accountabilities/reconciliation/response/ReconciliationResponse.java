package com.domanitech.accountability.modules.accountabilities.reconciliation.response;

import java.math.BigDecimal;
import java.util.List;

/**
 * Resultado completo da conciliação NF ↔ Comprovante para uma prestação de contas.
 *
 * @param totalNfs          Total de notas fiscais processadas.
 * @param totalReceipts     Total de comprovantes processados.
 * @param matched           Pares com correspondência exata (sem discrepâncias).
 * @param partialMatches    Pares encontrados mas com divergências.
 * @param unmatchedNfs      NFs sem comprovante correspondente.
 * @param unmatchedReceipts Comprovantes sem NF correspondente.
 * @param totalNfAmount     Soma dos valores das NFs.
 * @param totalReceiptAmount Soma dos valores dos comprovantes.
 * @param totalDifference   Diferença total entre NFs e comprovantes (NF - Receipt).
 * @param items             Linha a linha da conciliação.
 */
public record ReconciliationResponse(
        int totalNfs,
        int totalReceipts,
        int matched,
        int partialMatches,
        int unmatchedNfs,
        int unmatchedReceipts,
        BigDecimal totalNfAmount,
        BigDecimal totalReceiptAmount,
        BigDecimal totalDifference,
        List<ReconciliationItemResponse> items
) {}
