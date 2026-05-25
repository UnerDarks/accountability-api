package com.domanitech.accountability.infrastructure.messaging.event;

import java.util.UUID;

public record AccessRequestCreatedEvent(
        UUID id,
        String username,
        String email
) {
}
