package com.domanitech.accountability.modules.project.response;

import com.domanitech.accountability.modules.project.enums.ProjectStatus;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Builder
public record ProjectResponse(
        UUID         id,
        String       code,
        String       name,
        String       description,
        ProjectStatus status,
        String       responsibleName,
        String       responsibleEmail,
        LocalDate    startDate,
        LocalDate    endDate,
        BigDecimal   budget,
        Instant      createdAt,
        Instant      updatedAt
) {}
