package com.domanitech.accountability.modules.accountabilities.documents.file.request;

import jakarta.validation.constraints.Size;

public record ResolveDocumentFlagRequest(

        @Size(max = 500, message = "A resolução deve ter no máximo 500 caracteres")
        String resolution
) {}
