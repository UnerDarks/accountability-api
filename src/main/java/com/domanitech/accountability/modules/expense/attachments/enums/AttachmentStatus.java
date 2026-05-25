package com.domanitech.accountability.modules.expense.attachments.enums;

public enum AttachmentStatus {
    UPLOADED,           // arquivo enviado
    PROCESSING,         // em processamento
    OCR_PROCESSING,     // OCR em execução
    OCR_FAILED,         // falha ao subir para queue
    OCR_COMPLETED,      // OCR finalizado
    ANALYZING,          // análise de IA
    VALIDATED,          // validado automaticamente
    FLAGGED,            // suspeito (fraude, duplicado)
    REJECTED            // rejeitado
}
