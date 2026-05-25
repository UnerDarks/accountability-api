package com.domanitech.accountability.modules.workflow.runtime.mapper;

import com.domanitech.accountability.modules.workflow.runtime.entity.WorkflowInstanceEntity;
import com.domanitech.accountability.modules.workflow.runtime.entity.WorkflowStepExecutionEntity;
import com.domanitech.accountability.modules.workflow.runtime.response.StepExecutionResponse;
import com.domanitech.accountability.modules.workflow.runtime.response.WorkflowInstanceResponse;

import java.util.List;

public class WorkflowInstanceMapper {

    public static StepExecutionResponse toStepResponse(WorkflowStepExecutionEntity exec) {
        return new StepExecutionResponse(
                exec.getId(),
                exec.getStepOrder(),
                exec.getStep().getName(),
                exec.getStep().getApproverRole(),
                exec.getStatus(),
                exec.getPerformedBy() != null ? exec.getPerformedBy().getId() : null,
                exec.getComment(),
                exec.getSignature(),
                exec.getExecutedAt()
        );
    }

    public static WorkflowInstanceResponse toResponse(WorkflowInstanceEntity instance) {
        List<StepExecutionResponse> executions = instance.getExecutions().stream()
                .map(WorkflowInstanceMapper::toStepResponse)
                .toList();

        return new WorkflowInstanceResponse(
                instance.getId(),
                instance.getWorkflow().getId(),
                instance.getWorkflow().getName(),
                instance.getAccountability().getId(),
                instance.getStatus(),
                instance.getCurrentStepOrder(),
                instance.getStartedAt(),
                instance.getFinishedAt(),
                executions
        );
    }
}
