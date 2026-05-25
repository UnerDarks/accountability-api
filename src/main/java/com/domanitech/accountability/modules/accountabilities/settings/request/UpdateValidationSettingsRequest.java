package com.domanitech.accountability.modules.accountabilities.settings.request;

public record UpdateValidationSettingsRequest(
        String validationMode,
        boolean blockWithoutDocuments,
        boolean requireDocumentPerExpense,
        boolean blockDuplicateDocuments,
        boolean disallowZeroValue,
        boolean validateDates,
        boolean requireAllFields
) {}
