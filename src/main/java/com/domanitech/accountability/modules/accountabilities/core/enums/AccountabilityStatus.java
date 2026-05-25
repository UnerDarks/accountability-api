package com.domanitech.accountability.modules.accountabilities.core.enums;

public enum AccountabilityStatus {

    DRAFT,
    SUBMITTED,
    UNDER_REVIEW,
    ADJUSTMENT_REQUESTED,
    RESUBMITTED,
    READY_FOR_APPROVAL,
    APPROVED,
    REJECTED,
    CANCELLED;

    public boolean canEdit() {
        return this == DRAFT || this == ADJUSTMENT_REQUESTED;
    }

    public boolean isFinalStatus() {
        return this == APPROVED || this == REJECTED || this == CANCELLED;
    }

    public boolean canGoToReview() {
        return this == SUBMITTED || this == RESUBMITTED;
    }
}