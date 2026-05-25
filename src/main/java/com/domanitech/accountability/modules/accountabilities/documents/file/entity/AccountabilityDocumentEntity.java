package com.domanitech.accountability.modules.accountabilities.documents.file.entity;

import com.domanitech.accountability.modules.accountabilities.documents.folder.entity.AccountabilityFolderEntity;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.AccountabilityDocumentStatus;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.AccountabilityDocumentType;
import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "accountability_documents")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AccountabilityDocumentEntity extends AbstractBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "folder_id", nullable = false)
    private AccountabilityFolderEntity folder;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private AccountabilityDocumentType documentType;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AccountabilityDocumentStatus status = AccountabilityDocumentStatus.UPLOADED;

    @Column(nullable = false)
    private String storagePath;

    @Column(nullable = false)
    private String fileUrl;

    @Column(nullable = false)
    private String fileName;

    @Column(nullable = false)
    private String contentType;

    @Column(nullable = false)
    private Long fileSize;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "has_document")
    private boolean hasDocument;

    /** ID da linha do relatório com a qual este documento foi conciliado (automático ou manual). */
    @Column(name = "matched_report_line_id")
    private UUID matchedReportLineId;

    @OneToOne(mappedBy = "document", fetch = FetchType.LAZY)
    private AccountabilityDocumentOcrDetailsEntity ocrDetails;
}
