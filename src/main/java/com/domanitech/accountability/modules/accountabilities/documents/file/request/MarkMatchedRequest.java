package com.domanitech.accountability.modules.accountabilities.documents.file.request;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record MarkMatchedRequest(
    @NotNull UUID reportLineId
) {}
