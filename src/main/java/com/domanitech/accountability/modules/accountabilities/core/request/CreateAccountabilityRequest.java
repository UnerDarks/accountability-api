package com.domanitech.accountability.modules.accountabilities.core.request;

import com.domanitech.accountability.modules.accountabilities.core.enums.AccountabilityType;
import com.domanitech.accountability.modules.accountabilities.core.enums.Priority;

import java.time.LocalDate;
import java.util.UUID;

public record CreateAccountabilityRequest(
        String title,
        String description,
        AccountabilityType type,
        Priority priority,
        LocalDate startDate,
        LocalDate endDate,
        UUID projectId,
        String responsibleName
) {}
