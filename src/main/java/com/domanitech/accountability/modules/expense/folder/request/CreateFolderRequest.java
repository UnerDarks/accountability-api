package com.domanitech.accountability.modules.expense.folder.request;

import java.util.UUID;

public record CreateFolderRequest(
        UUID expenseId,
        String name,
        UUID parentId
) {}
