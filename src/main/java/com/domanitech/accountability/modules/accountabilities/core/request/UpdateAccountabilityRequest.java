package com.domanitech.accountability.modules.accountabilities.core.request;

import com.domanitech.accountability.modules.accountabilities.core.enums.AccountabilityStatus;
import com.domanitech.accountability.modules.accountabilities.core.enums.AccountabilityType;
import com.domanitech.accountability.modules.accountabilities.core.enums.Priority;

import java.time.LocalDate;

public record UpdateAccountabilityRequest(
        String title,
        String description,
        AccountabilityStatus status,
        AccountabilityType type,
        Priority priority,
        LocalDate startDate,
        LocalDate endDate
) {
}
