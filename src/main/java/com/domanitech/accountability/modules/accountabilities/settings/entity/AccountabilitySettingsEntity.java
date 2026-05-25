package com.domanitech.accountability.modules.accountabilities.settings.entity;

import com.domanitech.accountability.modules.accountabilities.core.entity.AccountabilityEntity;
import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "accountability_settings")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AccountabilitySettingsEntity extends AbstractBaseEntity {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "accountability_id", nullable = false, unique = true)
    private AccountabilityEntity accountability;

    // ─── Document settings ────────────────────────────────────────────────────
    @Builder.Default
    @Column(nullable = false)
    private boolean requireDocument = false;

    @Builder.Default
    @Column(nullable = false)
    private boolean allowSendWithoutReceipt = true;

    @Builder.Default
    @Column(nullable = false)
    private boolean autoOrganize = false;

    @Builder.Default
    @Column(nullable = false, length = 50)
    private String organizeBy = "date";

    // ─── Validation settings ──────────────────────────────────────────────────
    @Builder.Default
    @Column(nullable = false, length = 20)
    private String validationMode = "off";

    @Builder.Default
    @Column(nullable = false)
    private boolean blockWithoutDocuments = false;

    @Builder.Default
    @Column(nullable = false)
    private boolean requireDocumentPerExpense = false;

    @Builder.Default
    @Column(nullable = false)
    private boolean blockDuplicateDocuments = false;

    @Builder.Default
    @Column(nullable = false)
    private boolean disallowZeroValue = false;

    @Builder.Default
    @Column(nullable = false)
    private boolean validateDates = false;

    @Builder.Default
    @Column(nullable = false)
    private boolean requireAllFields = false;

    // ─── Notification settings ────────────────────────────────────────────────
    @Builder.Default
    @Column(nullable = false)
    private boolean notifyOnSubmit = false;

    @Builder.Default
    @Column(nullable = false)
    private boolean notifyOnApproval = false;

    @Builder.Default
    @Column(nullable = false)
    private boolean notifyOnRejection = false;

    @Builder.Default
    @Column(nullable = false)
    private boolean notifyOnComment = false;

    @Builder.Default
    @Column(nullable = false)
    private boolean emailChannel = false;

    @Builder.Default
    @Column(nullable = false)
    private boolean systemChannel = true;
}
