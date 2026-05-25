package com.domanitech.accountability.modules.workflow.runtime.repository;

import com.domanitech.accountability.modules.workflow.runtime.entity.WorkflowInstanceEntity;
import com.domanitech.accountability.modules.workflow.runtime.enums.WorkflowInstanceStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkflowInstanceRepository extends JpaRepository<WorkflowInstanceEntity, UUID> {
    Optional<WorkflowInstanceEntity> findByAccountabilityIdAndStatus(UUID accountabilityId, WorkflowInstanceStatus status);
    List<WorkflowInstanceEntity> findByStatus(WorkflowInstanceStatus status);
    boolean existsByAccountabilityIdAndStatus(UUID accountabilityId, WorkflowInstanceStatus status);
}
