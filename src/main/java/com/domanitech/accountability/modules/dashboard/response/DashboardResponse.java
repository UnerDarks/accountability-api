package com.domanitech.accountability.modules.dashboard.response;

import lombok.Builder;

import java.math.BigDecimal;
import java.util.List;

@Builder
public record DashboardResponse(
        // User
        String username,

        // Accountability counts
        int totalAccountabilities,
        int draftCount,
        int submittedCount,
        int underReviewCount,
        int approvedCount,
        int rejectedCount,
        int adjustmentCount,

        // Amounts
        BigDecimal totalAmount,
        BigDecimal approvedAmount,
        BigDecimal pendingAmount,

        // Monthly trend (last 12 months)
        List<MonthlyTotal> monthlyTotals,

        // Recent entries
        List<RecentAccountabilityItem> recentAccountabilities
) {}
