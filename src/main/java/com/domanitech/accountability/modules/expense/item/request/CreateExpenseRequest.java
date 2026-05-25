package com.domanitech.accountability.modules.expense.item.request;

import java.util.UUID;

public record CreateExpenseRequest(
        UUID accountabilityId,
        UUID categoryId,
        String description
) {
}
