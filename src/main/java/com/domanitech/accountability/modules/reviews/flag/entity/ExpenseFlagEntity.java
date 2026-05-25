package com.domanitech.accountability.modules.reviews.flag.entity;

import com.domanitech.accountability.modules.expense.item.entity.ExpenseEntity;
import com.domanitech.accountability.modules.reviews.flag.enums.FlagSeverity;
import com.domanitech.accountability.modules.reviews.flag.enums.FlagType;
import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "expense_flags")
@Getter
@Setter @NoArgsConstructor @AllArgsConstructor
@Builder
public class ExpenseFlagEntity extends AbstractBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "expense_id", nullable = false)
    private ExpenseEntity expense;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FlagType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FlagSeverity severity;

    @Column(length = 100)
    private String description;

    @Column
    private UUID createdBy;
}
