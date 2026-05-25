package com.domanitech.accountability.modules.workflow.runtime.repository;

import com.domanitech.accountability.modules.workflow.runtime.entity.WorkflowStepExecutionEntity;
import com.domanitech.accountability.modules.workflow.runtime.enums.StepExecutionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkflowStepExecutionRepository extends JpaRepository<WorkflowStepExecutionEntity, UUID> {
    List<WorkflowStepExecutionEntity> findByInstanceIdOrderByStepOrderAsc(UUID instanceId);
    Optional<WorkflowStepExecutionEntity> findByInstanceIdAndStepOrder(UUID instanceId, int stepOrder);
    List<WorkflowStepExecutionEntity> findByInstanceIdAndStatus(UUID instanceId, StepExecutionStatus status);
}
