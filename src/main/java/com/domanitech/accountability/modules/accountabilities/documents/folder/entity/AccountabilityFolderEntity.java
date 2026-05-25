package com.domanitech.accountability.modules.accountabilities.documents.folder.entity;

import com.domanitech.accountability.modules.accountabilities.core.entity.AccountabilityEntity;
import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentEntity;
import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;
import java.util.List;

@Entity
@Table(name = "accountability_folders")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AccountabilityFolderEntity extends AbstractBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "accountability_id", nullable = false)
    private AccountabilityEntity accountability;

    @Column(nullable = false, length = 100)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private AccountabilityFolderEntity parent;

    @OneToMany(mappedBy = "parent", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    private List<AccountabilityFolderEntity> children;

    @OneToMany(mappedBy = "folder", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    private List<AccountabilityDocumentEntity> documents;
}
