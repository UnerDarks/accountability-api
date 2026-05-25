package com.domanitech.accountability.infrastructure.messaging.event;

import com.domanitech.accountability.modules.expense.attachments.enums.AttachmentType;
import lombok.Builder;

import java.util.UUID;

@Builder
public record AttachmentUploadedEvent(
        UUID attachmentId,
        String filePath,
        AttachmentType type
) {}
