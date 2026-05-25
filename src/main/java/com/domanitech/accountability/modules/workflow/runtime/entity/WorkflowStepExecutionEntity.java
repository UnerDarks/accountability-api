package com.domanitech.accountability.modules.workflow.runtime.entity;

import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.workflow.definition.entity.WorkflowStepEntity;
import com.domanitech.accountability.modules.workflow.runtime.enums.StepExecutionStatus;
import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "workflow_step_executions", indexes = {
        @Index(name = "idx_step_exec_instance", columnList = "instance_id")
})
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class WorkflowStepExecutionEntity extends AbstractBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "instance_id", nullable = false)
    private WorkflowInstanceEntity instance;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "step_id", nullable = false)
    private WorkflowStepEntity step;

    @Column(name = "step_order", nullable = false)
    private int stepOrder;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    @Builder.Default
    private StepExecutionStatus status = StepExecutionStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "performed_by")
    private UserEntity performedBy;

    @Column(columnDefinition = "text")
    private String comment;

    @Column(columnDefinition = "text")
    private String signature;

    @Column(name = "executed_at")
    private Instant executedAt;
}
