package com.domanitech.accountability.modules.expense.item.response;

import com.domanitech.accountability.modules.expense.item.enums.ExpenseStatus;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Builder
public record ExpenseResponse(
   UUID id,
   UUID accountabilityId,
   UUID categoryId,
   String description,
   ExpenseStatus  status,
   boolean isActive,
   BigDecimal amount,
   Instant createdAt,
   Instant updatedAt,
   Instant deletedAt
) {}
