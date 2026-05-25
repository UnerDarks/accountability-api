package com.domanitech.accountability.modules.accountabilities.settings.response;

import lombok.Builder;

@Builder
public record DocumentSettingsResponse(
        boolean requireDocument,
        boolean allowSendWithoutReceipt,
        boolean autoOrganize,
        String organizeBy
) {}
