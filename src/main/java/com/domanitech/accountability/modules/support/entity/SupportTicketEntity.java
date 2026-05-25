package com.domanitech.accountability.modules.support.entity;

import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.support.enums.TicketCategory;
import com.domanitech.accountability.modules.support.enums.TicketPriority;
import com.domanitech.accountability.modules.support.enums.TicketStatus;
import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "support_tickets")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SupportTicketEntity extends AbstractBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Column(nullable = false, unique = true, length = 20)
    private String protocol;

    @Column(nullable = false, length = 200)
    private String subject;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TicketCategory category;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    @Column(nullable = false, length = 20)
    private TicketPriority priority = TicketPriority.MEDIUM;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    @Column(nullable = false, length = 20)
    private TicketStatus status = TicketStatus.OPEN;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column
    private String assignedTo;

    @Column
    private String resolution;

    @Column
    private Instant resolvedAt;
}
