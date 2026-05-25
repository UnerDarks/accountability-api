package com.domanitech.accountability.modules.notification.entity;

import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.notification.enums.NotificationType;
import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "notifications", indexes = {
        @Index(name = "idx_notifications_user_id",   columnList = "user_id"),
        @Index(name = "idx_notifications_read",      columnList = "user_id, read"),
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class NotificationEntity extends AbstractBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private NotificationType type;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(length = 500)
    private String body;

    /** Frontend route to navigate to when clicking the notification. */
    @Column(length = 300)
    private String link;

    @Builder.Default
    @Column(nullable = false)
    private boolean read = false;
}
