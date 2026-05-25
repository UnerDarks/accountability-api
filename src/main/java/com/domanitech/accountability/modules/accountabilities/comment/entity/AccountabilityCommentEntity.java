package com.domanitech.accountability.modules.accountabilities.comment.entity;

import com.domanitech.accountability.modules.accountabilities.core.entity.AccountabilityEntity;
import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "accountability_comments")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AccountabilityCommentEntity extends AbstractBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "accountability_id", nullable = false)
    private AccountabilityEntity accountability;

    @Column(name = "author_id", nullable = false)
    private UUID authorId;

    @Column(name = "author_name", nullable = false, length = 100)
    private String authorName;

    /** Papel do autor: "Sistema" | "Usuário" | "Revisor" | "Aprovador" */
    @Column(name = "author_role", nullable = false, length = 50)
    private String authorRole;

    @Column(nullable = false, length = 2000)
    private String content;
}
