package com.domanitech.accountability.modules.expense.attachments.enums;

public enum AttachmentType {

    /** Recibo de pagamento */
    RECEIPT,

    /** Nota fiscal */
    INVOICE,

    /** Extrato bancário — vinculado à prestação, não à despesa */
    BANK_STATEMENT,

    /** Relatório Excel — importado na criação da prestação */
    EXCEL_REPORT
}
