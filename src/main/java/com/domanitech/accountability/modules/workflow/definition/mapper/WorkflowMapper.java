package com.domanitech.accountability.modules.workflow.definition.mapper;

import com.domanitech.accountability.modules.workflow.definition.entity.WorkflowEntity;
import com.domanitech.accountability.modules.workflow.definition.entity.WorkflowStepEntity;
import com.domanitech.accountability.modules.workflow.definition.response.WorkflowResponse;
import com.domanitech.accountability.modules.workflow.definition.response.WorkflowStepResponse;

import java.util.List;

public class WorkflowMapper {

    public static WorkflowStepResponse toStepResponse(WorkflowStepEntity step) {
        return new WorkflowStepResponse(
                step.getId(),
                step.getStepOrder(),
                step.getName(),
                step.getApproverRole(),
                step.getApproverUser() != null ? step.getApproverUser().getId() : null,
                step.isRequired()
        );
    }

    public static WorkflowResponse toResponse(WorkflowEntity workflow) {
        List<WorkflowStepResponse> steps = workflow.getSteps().stream()
                .map(WorkflowMapper::toStepResponse)
                .toList();

        return new WorkflowResponse(
                workflow.getId(),
                workflow.getName(),
                workflow.getDescription(),
                workflow.isActive(),
                steps
        );
    }
}
