package com.domanitech.accountability.modules.accountabilities.documents.folder.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateFolderRequest(
    @NotBlank @Size(max = 100) String name,
    UUID parentId
) {}
