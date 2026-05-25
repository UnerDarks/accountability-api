package com.domanitech.accountability.modules.workflow.definition.repository;

import com.domanitech.accountability.modules.workflow.definition.entity.WorkflowEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface WorkflowRepository extends JpaRepository<WorkflowEntity, UUID> {
    List<WorkflowEntity> findByActiveTrue();
}
