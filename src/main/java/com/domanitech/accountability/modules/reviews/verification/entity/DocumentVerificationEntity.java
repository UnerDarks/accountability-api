package com.domanitech.accountability.modules.reviews.verification.entity;

import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentEntity;
import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.reviews.accountability.entity.AccountabilityReviewEntity;
import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Rastreia quais documentos foram verificados pelo analista em um ciclo de revisão.
 * Constraint única (review_id, document_id) garante que um doc só aparece uma vez por ciclo.
 */
@Entity
@Table(
    name = "accountability_document_verifications",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_verification_review_document",
        columnNames = { "review_id", "document_id" }
    )
)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DocumentVerificationEntity extends AbstractBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "review_id", nullable = false)
    private AccountabilityReviewEntity review;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id", nullable = false)
    private AccountabilityDocumentEntity document;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "verified_by_id", nullable = false)
    private UserEntity verifiedBy;

    @Column(nullable = false)
    @Builder.Default
    private Instant verifiedAt = Instant.now();
}
