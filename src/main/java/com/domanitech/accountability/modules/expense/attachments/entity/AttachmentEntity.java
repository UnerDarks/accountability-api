package com.domanitech.accountability.modules.expense.attachments.entity;

import com.domanitech.accountability.modules.expense.folder.entity.FolderEntity;
import com.domanitech.accountability.modules.expense.item.entity.ExpenseEntity;
import com.domanitech.accountability.modules.expense.attachments.enums.AttachmentStatus;
import com.domanitech.accountability.modules.expense.attachments.enums.AttachmentType;
import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "attachments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AttachmentEntity extends AbstractBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "expense_id", nullable = false)
    private ExpenseEntity expense;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private AttachmentType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 100)
    private AttachmentStatus status;

    @Column(nullable = false)
    private String storagePath;

    @Column(nullable = false)
    private String fileUrl;

    @Column(nullable = false)
    private String fileName;

    @ManyToOne
    @JoinColumn(name = "folder_id")
    private FolderEntity folder;

    @Column(nullable = false)
    private String contentType;

    @Column(nullable = false)
    private Long fileSize;

    @Column(name = "created_by")
    private UUID createdBy;
}
