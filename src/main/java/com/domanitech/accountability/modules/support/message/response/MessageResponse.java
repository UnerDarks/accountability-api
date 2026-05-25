package com.domanitech.accountability.modules.support.message.response;

import com.domanitech.accountability.modules.support.message.enums.MessageSenderRole;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record MessageResponse(
        UUID id,
        UUID ticketId,
        UUID senderId,
        String senderName,
        MessageSenderRole senderRole,
        String content,
        Instant createdAt
) {}
