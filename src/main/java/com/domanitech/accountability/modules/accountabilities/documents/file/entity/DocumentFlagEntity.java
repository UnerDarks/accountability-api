package com.domanitech.accountability.modules.accountabilities.documents.file.entity;

import com.domanitech.accountability.modules.accountabilities.documents.file.enums.DocumentFlagServerty;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.DocumentFlagSource;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.DocumentFlagStatus;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.DocumentFlagType;
import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "accountability_document_flags")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocumentFlagEntity extends AbstractBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id", nullable = false)
    private AccountabilityDocumentEntity document;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private DocumentFlagStatus flagStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private DocumentFlagType flagType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private DocumentFlagSource source;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private DocumentFlagServerty serverty;

    @Column(length = 500)
    private String note;

    @ManyToOne
    @JoinColumn(name = "flagged_by", nullable = false)
    private UserEntity flaggedBy;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    /* metadata: {
    *   "expectedValue": 100,
    *   "actualValue": 120,
    *   "confidence": 0.87
    * }*/
    @Column(columnDefinition = "jsonb")
    private String metadata;

    @ManyToOne
    @JoinColumn(name = "resolved_by")
    private UserEntity resolvedBy;

    @Column(name = "resolution", length = 500)
    private String resolution;

    public boolean isResolved() {
        return resolvedAt != null;
    }
}
