package com.domanitech.accountability.modules.accountabilities.documents.link.entity;

import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentEntity;
import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(
    name = "document_links",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_document_links_nf_receipt",
        columnNames = {"nota_fiscal_id", "receipt_id"}
    )
)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DocumentLinkEntity extends AbstractBaseEntity {

    @Column(name = "accountability_id", nullable = false)
    private UUID accountabilityId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nota_fiscal_id", nullable = false)
    private AccountabilityDocumentEntity notaFiscal;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "receipt_id", nullable = false)
    private AccountabilityDocumentEntity receipt;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(length = 500)
    private String note;
}
