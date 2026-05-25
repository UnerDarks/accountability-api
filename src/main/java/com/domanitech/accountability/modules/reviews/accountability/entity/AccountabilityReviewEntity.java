package com.domanitech.accountability.modules.reviews.accountability.entity;

import com.domanitech.accountability.modules.accountabilities.core.entity.AccountabilityEntity;
import com.domanitech.accountability.modules.reviews.accountability.enums.AccountabilityReviewStatus;
import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "accountability_reviews")
@Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
public class AccountabilityReviewEntity extends AbstractBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "accountability_id", nullable = false)
    private AccountabilityEntity accountability;
    

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewer_id")
    private UserEntity reviewer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AccountabilityReviewStatus status;

    @Column(length = 500)
    private String comment;

    @Column
    private UUID createdBy;

    @Column
    private Instant startedAt;

    @Column
    private Instant finishedAt;
}
