package com.domanitech.accountability.modules.workflow.runtime.response;

import com.domanitech.accountability.modules.workflow.runtime.enums.WorkflowInstanceStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record WorkflowInstanceResponse(
        UUID id,
        UUID workflowId,
        String workflowName,
        UUID accountabilityId,
        WorkflowInstanceStatus status,
        int currentStepOrder,
        Instant startedAt,
        Instant finishedAt,
        List<StepExecutionResponse> executions
) {}
