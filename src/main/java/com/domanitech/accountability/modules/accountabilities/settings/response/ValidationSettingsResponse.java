package com.domanitech.accountability.modules.accountabilities.settings.response;

import lombok.Builder;

@Builder
public record ValidationSettingsResponse(
        String validationMode,
        boolean blockWithoutDocuments,
        boolean requireDocumentPerExpense,
        boolean blockDuplicateDocuments,
        boolean disallowZeroValue,
        boolean validateDates,
        boolean requireAllFields
) {}
