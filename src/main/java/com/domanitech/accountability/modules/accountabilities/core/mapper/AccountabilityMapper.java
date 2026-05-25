package com.domanitech.accountability.modules.accountabilities.core.mapper;

import com.domanitech.accountability.modules.accountabilities.core.entity.AccountabilityEntity;
import com.domanitech.accountability.modules.accountabilities.core.enums.AccountabilityStatus;
import com.domanitech.accountability.modules.accountabilities.core.enums.Priority;
import com.domanitech.accountability.modules.accountabilities.core.request.CreateAccountabilityRequest;
import com.domanitech.accountability.modules.accountabilities.core.request.UpdateAccountabilityRequest;
import com.domanitech.accountability.modules.accountabilities.core.response.AccountabilityResponse;

import java.math.BigDecimal;

public class AccountabilityMapper {

    public static AccountabilityEntity toEntity(CreateAccountabilityRequest req, String code) {
        return AccountabilityEntity.builder()
                .code(code)
                .title(req.title())
                .description(req.description())
                .status(AccountabilityStatus.DRAFT)
                .type(req.type())
                .priority(req.priority() != null ? req.priority() : Priority.MEDIUM)
                .totalAmount(BigDecimal.ZERO)
                .startDate(req.startDate())
                .endDate(req.endDate())
                .responsibleName(req.responsibleName())
                .build();
    }

    public static AccountabilityResponse toResponse(AccountabilityEntity entity) {
        return AccountabilityResponse.builder()
                .id(entity.getId())
                .userId(entity.getUser().getId())
                .username(entity.getUser().getUsername())
                .code(entity.getCode())
                .title(entity.getTitle())
                .description(entity.getDescription())
                .status(entity.getStatus())
                .type(entity.getType())
                .priority(entity.getPriority())
                .totalAmount(entity.getTotalAmount())
                .startDate(entity.getStartDate())
                .endDate(entity.getEndDate())
                .reportFileUrl(entity.getReportFileUrl())
                .reportFileName(entity.getReportFileName())
                .projectId(entity.getProject() != null ? entity.getProject().getId() : null)
                .projectName(entity.getProject() != null ? entity.getProject().getName() : null)
                .responsibleName(entity.getResponsibleName())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .deletedAt(entity.getDeletedAt())
                .build();
    }

    public static void updateEntity(
            AccountabilityEntity entity,
            UpdateAccountabilityRequest req
    ) {
        entity.setTitle(req.title());
        entity.setDescription(req.description());
        entity.setType(req.type());
        if (req.priority() != null) {
            entity.setPriority(req.priority());
        }
        if (req.startDate() != null) {
            entity.setStartDate(req.startDate());
        }
        if (req.endDate() != null) {
            entity.setEndDate(req.endDate());
        }
    }
}
