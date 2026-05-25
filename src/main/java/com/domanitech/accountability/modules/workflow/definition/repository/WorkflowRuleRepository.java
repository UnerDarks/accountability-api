package com.domanitech.accountability.modules.workflow.definition.repository;

import com.domanitech.accountability.modules.accountabilities.core.enums.AccountabilityType;
import com.domanitech.accountability.modules.workflow.definition.entity.WorkflowRuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface WorkflowRuleRepository extends JpaRepository<WorkflowRuleEntity, UUID> {

    @Query("""
            SELECT r FROM WorkflowRuleEntity r
            WHERE r.workflow.active = true
              AND (r.accountabilityType IS NULL OR r.accountabilityType = :type)
              AND (r.minAmount IS NULL OR r.minAmount <= :amount)
              AND (r.maxAmount IS NULL OR r.maxAmount >= :amount)
            ORDER BY r.priority DESC
            """)
    List<WorkflowRuleEntity> findMatchingRules(
            @Param("type") AccountabilityType type,
            @Param("amount") BigDecimal amount
    );
}
