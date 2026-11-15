package com.ecol.notificationService.enums;

/** Must stay in sync with auth-service's AuthEventType. */
public enum AuthEventType {
    OTP_REQUESTED,
    EMAIL_VERIFIED,
    MAGIC_LINK_REQUESTED,
    PASSWORD_RESET_REQUESTED,
    PASSWORD_CHANGED,
    ACCOUNT_BLOCKED,
    ACCOUNT_UNBLOCKED,
    ACCOUNT_DELETED,
    ACCOUNT_LOCKED,
    LOGIN_SUCCESS,
    LOGIN_FAILED
}