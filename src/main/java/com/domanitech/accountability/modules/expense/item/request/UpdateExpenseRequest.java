package com.domanitech.accountability.modules.expense.item.request;

import java.util.UUID;

public record UpdateExpenseRequest(
        UUID categoryId,
        String description
) {
}
