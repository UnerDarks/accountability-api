package com.domanitech.accountability.modules.category.entity;

import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

/**
 * Entidade independente de Categoria.
 * Desacoplada do módulo Expense — pode ser usada por qualquer contexto do sistema.
 */
@Entity
@Table(
        name = "expense_categories",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_category_name", columnNames = "name")
        }
)
@Getter @Setter
@AllArgsConstructor @NoArgsConstructor
@Builder
public class CategoryEntity extends AbstractBaseEntity {

    @Column(length = 150, nullable = false)
    private String name;

    @Column(length = 255)
    private String description;

    @Builder.Default
    @Column(nullable = false)
    private boolean isActive = true;
}
