package com.domanitech.accountability.modules.workflow.definition.response;

import java.util.List;
import java.util.UUID;

public record WorkflowResponse(
        UUID id,
        String name,
        String description,
        boolean active,
        List<WorkflowStepResponse> steps
) {}
