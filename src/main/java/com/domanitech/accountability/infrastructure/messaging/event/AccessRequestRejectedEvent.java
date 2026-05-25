package com.domanitech.accountability.infrastructure.messaging.event;

import lombok.Builder;

import java.util.UUID;

@Builder
public record AccessRequestRejectedEvent(
        UUID id,
        String username,
        String email,
        String reason
) {}
