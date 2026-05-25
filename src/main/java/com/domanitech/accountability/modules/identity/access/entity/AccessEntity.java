package com.domanitech.accountability.modules.identity.access.entity;

import com.domanitech.accountability.modules.identity.access.enums.AccessStatus;
import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.*;

@Entity
@Table(name = "access_requests")
@Getter @Setter
@AllArgsConstructor @NoArgsConstructor
@Builder
public class AccessEntity extends AbstractBaseEntity {

    private String username;
    private String email;
    private String reason;
    private String requestedRole;

    @Enumerated(EnumType.STRING)
    private AccessStatus status;
}
