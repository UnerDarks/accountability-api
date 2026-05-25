package com.domanitech.accountability.modules.support.message.mapper;

import com.domanitech.accountability.modules.support.message.entity.SupportMessageEntity;
import com.domanitech.accountability.modules.support.message.response.MessageResponse;

public class MessageMapper {

    public static MessageResponse toResponse(SupportMessageEntity entity) {
        return MessageResponse.builder()
                .id(entity.getId())
                .ticketId(entity.getTicket().getId())
                .senderId(entity.getSender() != null ? entity.getSender().getId() : null)
                .senderName(entity.getSenderName())
                .senderRole(entity.getSenderRole())
                .content(entity.getContent())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
