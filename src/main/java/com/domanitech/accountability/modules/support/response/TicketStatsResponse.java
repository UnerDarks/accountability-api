package com.domanitech.accountability.modules.support.response;

public record TicketStatsResponse(
        long open,
        long inProgress,
        long resolvedThisMonth
) {}
