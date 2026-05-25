package com.domanitech.accountability.modules.accountabilities.settings.request;

public record UpdateNotificationSettingsRequest(
        boolean notifyOnSubmit,
        boolean notifyOnApproval,
        boolean notifyOnRejection,
        boolean notifyOnComment,
        boolean emailChannel,
        boolean systemChannel
) {}
