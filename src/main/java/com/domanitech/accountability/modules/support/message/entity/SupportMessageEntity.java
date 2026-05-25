package com.domanitech.accountability.modules.support.message.entity;

import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.support.entity.SupportTicketEntity;
import com.domanitech.accountability.modules.support.message.enums.MessageSenderRole;
import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "support_messages")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SupportMessageEntity extends AbstractBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ticket_id", nullable = false)
    private SupportTicketEntity ticket;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sender_id")
    private UserEntity sender;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MessageSenderRole senderRole;

    @Column(nullable = false, length = 2000)
    private String content;

    @Column(length = 100)
    private String senderName;
}
