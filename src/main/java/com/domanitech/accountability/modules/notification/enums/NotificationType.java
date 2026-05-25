package com.domanitech.accountability.modules.notification.enums;

public enum NotificationType {
    // Access requests
    ACCESS_REQUEST_CREATED,
    ACCESS_REQUEST_APPROVED,
    ACCESS_REQUEST_REJECTED,

    // Accountability lifecycle
    ACCOUNTABILITY_SUBMITTED,
    ACCOUNTABILITY_APPROVED,
    ACCOUNTABILITY_REJECTED,
    ACCOUNTABILITY_RETURNED,
    ACCOUNTABILITY_REPORT_PROCESSED,

    // Support
    SUPPORT_TICKET_ANSWERED,
    SUPPORT_TICKET_CLOSED,

    // System
    SYSTEM,
}
