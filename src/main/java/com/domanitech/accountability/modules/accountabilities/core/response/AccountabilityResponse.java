package com.domanitech.accountability.modules.accountabilities.core.response;

import com.domanitech.accountability.modules.accountabilities.core.enums.AccountabilityStatus;
import com.domanitech.accountability.modules.accountabilities.core.enums.AccountabilityType;
import com.domanitech.accountability.modules.accountabilities.core.enums.Priority;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Builder
public record AccountabilityResponse(
    UUID id,
    UUID userId,
    String username,
    String code,
    String title,
    String description,
    AccountabilityStatus status,
    AccountabilityType type,
    Priority priority,
    BigDecimal totalAmount,
    LocalDate startDate,
    LocalDate endDate,
    String reportFileUrl,
    String reportFileName,
    UUID projectId,
    String projectName,
    String responsibleName,
    Instant createdAt,
    Instant updatedAt,
    Instant deletedAt
){}
