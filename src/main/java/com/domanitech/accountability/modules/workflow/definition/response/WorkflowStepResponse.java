package com.domanitech.accountability.modules.workflow.definition.response;

import com.domanitech.accountability.modules.workflow.definition.enums.ApproverRole;

import java.util.UUID;

public record WorkflowStepResponse(
        UUID id,
        int stepOrder,
        String name,
        ApproverRole approverRole,
        UUID approverUserId,
        boolean required
) {}
