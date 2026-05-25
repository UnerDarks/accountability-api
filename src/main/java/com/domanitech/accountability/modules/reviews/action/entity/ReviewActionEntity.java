package com.domanitech.accountability.modules.reviews.action.entity;

import com.domanitech.accountability.modules.accountabilities.core.entity.AccountabilityEntity;
import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.reviews.action.enums.ReviewActionType;
import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "review_actions",
        indexes = {
                @Index(name = "idx_review_action_accountability", columnList = "accountability_id"),
                @Index(name = "idx_review_action_user", columnList = "performed_by")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReviewActionEntity extends AbstractBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "accountability_id", nullable = false)
    private AccountabilityEntity accountability;

    @Enumerated(EnumType.STRING)
    @Column(name = "action_type", nullable = false)
    private ReviewActionType actionType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "performed_by", nullable = false)
    private UserEntity performedBy;

    @Column(columnDefinition = "text")
    private String comment;

    @Column(columnDefinition = "text")
    private String metadata;
}
