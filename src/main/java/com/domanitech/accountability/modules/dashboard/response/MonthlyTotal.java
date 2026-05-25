package com.domanitech.accountability.modules.dashboard.response;

import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record MonthlyTotal(
        String month,
        BigDecimal total,
        BigDecimal approved,
        int count
) {}
