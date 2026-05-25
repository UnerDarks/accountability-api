package com.domanitech.accountability.modules.workflow.definition.entity;

import com.domanitech.accountability.modules.accountabilities.core.enums.AccountabilityType;
import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "workflow_rules")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class WorkflowRuleEntity extends AbstractBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workflow_id", nullable = false)
    private WorkflowEntity workflow;

    @Enumerated(EnumType.STRING)
    @Column(name = "accountability_type", length = 50)
    private AccountabilityType accountabilityType;

    @Column(name = "min_amount", precision = 15, scale = 2)
    private BigDecimal minAmount;

    @Column(name = "max_amount", precision = 15, scale = 2)
    private BigDecimal maxAmount;

    @Column(nullable = false)
    @Builder.Default
    private int priority = 0;
}
