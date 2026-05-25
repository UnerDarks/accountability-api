package com.domanitech.accountability.modules.support.response;

import com.domanitech.accountability.modules.support.enums.TicketCategory;
import com.domanitech.accountability.modules.support.enums.TicketPriority;
import com.domanitech.accountability.modules.support.enums.TicketStatus;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record TicketResponse(
        UUID id,
        String protocol,
        String subject,
        TicketCategory category,
        TicketPriority priority,
        TicketStatus status,
        String description,
        String assignedTo,
        String resolution,
        UUID userId,
        String userEmail,
        String userName,
        Instant resolvedAt,
        Instant createdAt,
        Instant updatedAt
) {}
