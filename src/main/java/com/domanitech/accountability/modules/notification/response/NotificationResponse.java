package com.domanitech.accountability.modules.notification.response;

import com.domanitech.accountability.modules.notification.enums.NotificationType;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID           id,
        NotificationType type,
        String         title,
        String         body,
        String         link,
        boolean        read,
        Instant        createdAt
) {}
