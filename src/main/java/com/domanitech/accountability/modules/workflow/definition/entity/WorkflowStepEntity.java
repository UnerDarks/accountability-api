package com.domanitech.accountability.modules.workflow.definition.entity;

import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.workflow.definition.enums.ApproverRole;
import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "workflow_steps")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class WorkflowStepEntity extends AbstractBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workflow_id", nullable = false)
    private WorkflowEntity workflow;

    @Column(name = "step_order", nullable = false)
    private int stepOrder;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "approver_role", nullable = false, length = 50)
    private ApproverRole approverRole;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approver_user_id")
    private UserEntity approverUser;

    @Column(nullable = false)
    @Builder.Default
    private boolean required = true;
}
