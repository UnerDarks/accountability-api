package com.domanitech.accountability.modules.accountabilities.reconciliation.enums;

/**
 * Tipo de discrepância encontrada entre NF e comprovante.
 *
 * AMOUNT_MISMATCH           – Valores não batem (diferença acima da tolerância de R$ 0,01).
 * SUPPLIER_MISMATCH         – Nome ou CNPJ do fornecedor diverge.
 * DATE_MISMATCH             – Datas distantes além do tolerado (> 60 dias).
 * DOCUMENT_NUMBER_MISMATCH  – Número do documento difere (OCR pode ter lido diferente).
 */
public enum DiscrepancyType {
    AMOUNT_MISMATCH,
    SUPPLIER_MISMATCH,
    DATE_MISMATCH,
    DOCUMENT_NUMBER_MISMATCH
}
