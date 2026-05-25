package com.domanitech.accountability.modules.help.entity;

import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "help_articles")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class HelpArticleEntity extends AbstractBaseEntity {

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(length = 80)
    private String category;

    @Column(nullable = false)
    @Builder.Default
    private boolean published = false;

    @Column(name = "display_order", nullable = false)
    @Builder.Default
    private int displayOrder = 0;
}
