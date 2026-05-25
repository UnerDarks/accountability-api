package com.domanitech.accountability.modules.accountabilities.documents.file.enums;

/**
 * Ciclo de vida do processamento de um AccountabilityDocument.
 *
 * UPLOADED        → arquivo recebido, aguardando processamento
 * PROCESSING      → consumer está rodando (OCR / validação)
 * OCR_COMPLETED   → extração OCR finalizada com sucesso
 * VALIDATED       → documento validado (ex.: extrato bancário, que não precisa de OCR)
 * FAILED          → falha no processamento (vai para DLQ)
 */
public enum AccountabilityDocumentStatus {
    UPLOADED,
    PROCESSING,
    OCR_COMPLETED,
    VALIDATED,
    FAILED
}
