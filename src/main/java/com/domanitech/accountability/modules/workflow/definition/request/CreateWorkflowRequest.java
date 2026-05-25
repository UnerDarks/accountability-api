package com.domanitech.accountability.modules.workflow.definition.request;

import jakarta.validation.constraints.NotBlank;

public record CreateWorkflowRequest(
        @NotBlank String name,
        String description
) {}
