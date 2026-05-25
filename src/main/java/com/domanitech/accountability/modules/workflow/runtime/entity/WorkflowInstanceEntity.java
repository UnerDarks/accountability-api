package com.domanitech.accountability.modules.workflow.runtime.entity;

import com.domanitech.accountability.modules.accountabilities.core.entity.AccountabilityEntity;
import com.domanitech.accountability.modules.workflow.definition.entity.WorkflowEntity;
import com.domanitech.accountability.modules.workflow.runtime.enums.WorkflowInstanceStatus;
import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "workflow_instances", indexes = {
        @Index(name = "idx_workflow_instance_accountability", columnList = "accountability_id")
})
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class WorkflowInstanceEntity extends AbstractBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workflow_id", nullable = false)
    private WorkflowEntity workflow;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "accountability_id", nullable = false)
    private AccountabilityEntity accountability;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    @Builder.Default
    private WorkflowInstanceStatus status = WorkflowInstanceStatus.IN_PROGRESS;

    @Column(name = "current_step_order", nullable = false)
    @Builder.Default
    private int currentStepOrder = 1;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @OneToMany(mappedBy = "instance", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("stepOrder ASC")
    @Builder.Default
    private List<WorkflowStepExecutionEntity> executions = new ArrayList<>();
}
