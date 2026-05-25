package com.domanitech.accountability.modules.accountabilities.reconciliation.enums;

/**
 * Status do par NF ↔ Comprovante após a conciliação.
 *
 * MATCHED           – NF e comprovante encontrados e com dados consistentes.
 * PARTIAL_MATCH     – Par encontrado, mas há discrepâncias (valor, fornecedor, data).
 * UNMATCHED_NF      – Nota fiscal sem comprovante correspondente.
 * UNMATCHED_RECEIPT – Comprovante sem nota fiscal correspondente.
 */
public enum ReconciliationStatus {
    MATCHED,
    PARTIAL_MATCH,
    UNMATCHED_NF,
    UNMATCHED_RECEIPT
}
