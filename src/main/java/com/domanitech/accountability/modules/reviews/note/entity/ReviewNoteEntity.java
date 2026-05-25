package com.domanitech.accountability.modules.reviews.note.entity;

import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.reviews.accountability.entity.AccountabilityReviewEntity;
import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "accountability_review_notes")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ReviewNoteEntity extends AbstractBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "review_id", nullable = false)
    private AccountabilityReviewEntity review;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id", nullable = false)
    private UserEntity author;

    @Column(nullable = false, length = 1000)
    private String content;
}
