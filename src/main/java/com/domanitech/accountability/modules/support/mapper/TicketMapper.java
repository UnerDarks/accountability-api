package com.domanitech.accountability.modules.support.mapper;

import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.support.entity.SupportTicketEntity;
import com.domanitech.accountability.modules.support.enums.TicketPriority;
import com.domanitech.accountability.modules.support.enums.TicketStatus;
import com.domanitech.accountability.modules.support.request.CreateTicketRequest;
import com.domanitech.accountability.modules.support.response.TicketResponse;

public class TicketMapper {

    public static SupportTicketEntity toEntity(CreateTicketRequest req, UserEntity user, String protocol) {
        return SupportTicketEntity.builder()
                .user(user)
                .protocol(protocol)
                .subject(req.subject())
                .category(req.category())
                .priority(req.priority() != null ? req.priority() : TicketPriority.MEDIUM)
                .status(TicketStatus.OPEN)
                .description(req.description())
                .build();
    }

    public static TicketResponse toResponse(SupportTicketEntity entity) {
        return TicketResponse.builder()
                .id(entity.getId())
                .protocol(entity.getProtocol())
                .subject(entity.getSubject())
                .category(entity.getCategory())
                .priority(entity.getPriority())
                .status(entity.getStatus())
                .description(entity.getDescription())
                .assignedTo(entity.getAssignedTo())
                .resolution(entity.getResolution())
                .userId(entity.getUser().getId())
                .userEmail(entity.getUser().getEmail())
                .userName(entity.getUser().getUsername())
                .resolvedAt(entity.getResolvedAt())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
