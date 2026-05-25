package com.domanitech.accountability.modules.accountabilities.documents.link.request;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record DocumentLinkRequest(
        @NotNull(message = "notaFiscalId é obrigatório") UUID notaFiscalId,
        @NotNull(message = "receiptId é obrigatório")    UUID receiptId,
        String note
) {}
