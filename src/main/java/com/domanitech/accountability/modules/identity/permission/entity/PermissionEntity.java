package com.domanitech.accountability.modules.identity.permission.entity;

import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
        name = "permissions",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = {"module", "resource", "action"})
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PermissionEntity extends AbstractBaseEntity {

    @Column(name = "module", nullable = false)
    private String module;

    @Column(name = "resource", nullable = false)
    private String resource;

    @Column(name = "action", nullable = false, length = 50)
    private String action;
}