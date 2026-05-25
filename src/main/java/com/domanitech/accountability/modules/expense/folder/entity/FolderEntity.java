package com.domanitech.accountability.modules.expense.folder.entity;

import com.domanitech.accountability.modules.expense.attachments.entity.AttachmentEntity;
import com.domanitech.accountability.modules.expense.item.entity.ExpenseEntity;
import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Table(name = "folders")
@Getter @Setter
@AllArgsConstructor @NoArgsConstructor
@Builder
public class FolderEntity extends AbstractBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "expense_id", nullable = false)
    private ExpenseEntity expense;

    @Column(nullable = false)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private FolderEntity parent;

    @OneToMany(mappedBy = "parent", fetch = FetchType.LAZY)
    private List<FolderEntity> children;

    @OneToMany(mappedBy = "folder", fetch = FetchType.LAZY)
    private List<AttachmentEntity> attachments;
}