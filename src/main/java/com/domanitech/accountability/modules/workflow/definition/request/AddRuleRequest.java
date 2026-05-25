package com.domanitech.accountability.modules.workflow.definition.request;

import com.domanitech.accountability.modules.accountabilities.core.enums.AccountabilityType;

import java.math.BigDecimal;

public record AddRuleRequest(
        AccountabilityType accountabilityType,
        BigDecimal minAmount,
        BigDecimal maxAmount,
        int priority
) {}
