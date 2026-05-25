package com.domanitech.accountability.modules.project.entity;

import com.domanitech.accountability.modules.project.enums.ProjectStatus;
import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "projects")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ProjectEntity extends AbstractBaseEntity {

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 500)
    private String description;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ProjectStatus status = ProjectStatus.PLANNING;

    @Column(length = 150)
    private String responsibleName;

    @Column(length = 150)
    private String responsibleEmail;

    @Column
    private LocalDate startDate;

    @Column
    private LocalDate endDate;

    @Column(scale = 2, precision = 18)
    private BigDecimal budget;
}
