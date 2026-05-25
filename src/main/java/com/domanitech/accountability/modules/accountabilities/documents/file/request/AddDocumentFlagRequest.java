package com.domanitech.accountability.modules.accountabilities.documents.file.request;

import com.domanitech.accountability.modules.accountabilities.documents.file.enums.DocumentFlagServerty;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.DocumentFlagType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AddDocumentFlagRequest(

        @NotNull(message = "O tipo da flag é obrigatório")
        DocumentFlagType flagType,

        @NotNull(message = "A severidade é obrigatória")
        DocumentFlagServerty serverty,

        @Size(max = 500, message = "A observação deve ter no máximo 500 caracteres")
        String note,

        /** JSON livre para metadados contextuais, ex: {"expectedValue":100,"actualValue":120} */
        String metadata
) {}
