package com.domanitech.accountability.modules.accountabilities.settings.request;

public record UpdateDocumentSettingsRequest(
        boolean requireDocument,
        boolean allowSendWithoutReceipt,
        boolean autoOrganize,
        String organizeBy
) {}
