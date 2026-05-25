package com.domanitech.accountability.modules.workflow.definition.request;

import com.domanitech.accountability.modules.workflow.definition.enums.ApproverRole;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AddStepRequest(
        @NotBlank String name,
        @NotNull @Min(1) int stepOrder,
        @NotNull ApproverRole approverRole,
        UUID approverUserId,
        boolean required
) {}
