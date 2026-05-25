package com.domanitech.accountability.modules.workflow.runtime.response;

import com.domanitech.accountability.modules.workflow.definition.enums.ApproverRole;
import com.domanitech.accountability.modules.workflow.runtime.enums.StepExecutionStatus;

import java.time.Instant;
import java.util.UUID;

public record StepExecutionResponse(
        UUID id,
        int stepOrder,
        String stepName,
        ApproverRole approverRole,
        StepExecutionStatus status,
        UUID performedBy,
        String comment,
        String signature,
        Instant executedAt
) {}
