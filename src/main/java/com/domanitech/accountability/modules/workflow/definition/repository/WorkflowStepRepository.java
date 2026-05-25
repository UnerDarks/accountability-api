package com.domanitech.accountability.modules.workflow.definition.repository;

import com.domanitech.accountability.modules.workflow.definition.entity.WorkflowStepEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface WorkflowStepRepository extends JpaRepository<WorkflowStepEntity, UUID> {
    List<WorkflowStepEntity> findByWorkflowIdOrderByStepOrderAsc(UUID workflowId);
}
