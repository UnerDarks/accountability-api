package com.domanitech.accountability.modules.expense.folder.request;

import java.util.UUID;

public record UpdateFolderRequest(
        String name,
        UUID parentId
) {}
