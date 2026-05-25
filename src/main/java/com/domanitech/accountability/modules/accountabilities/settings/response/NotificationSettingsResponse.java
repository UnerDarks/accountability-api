package com.domanitech.accountability.modules.accountabilities.settings.response;

import lombok.Builder;

@Builder
public record NotificationSettingsResponse(
        boolean notifyOnSubmit,
        boolean notifyOnApproval,
        boolean notifyOnRejection,
        boolean notifyOnComment,
        boolean emailChannel,
        boolean systemChannel
) {}
