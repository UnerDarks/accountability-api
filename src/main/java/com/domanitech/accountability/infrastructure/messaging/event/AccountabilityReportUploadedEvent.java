package com.domanitech.accountability.infrastructure.messaging.event;

import lombok.Builder;

import java.util.UUID;

@Builder
public record AccountabilityReportUploadedEvent(
        UUID accountabilityId,
        String filePath
) {}
