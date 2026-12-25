package com.healthtracker.osgi.core.api;

// What can appear in the audit log. Same list as the Spring Boot app.
public enum AuditAction {
    REGISTER, LOGIN, LOGIN_FAILED, LOGIN_BLOCKED,
    PASSWORD_RESET_REQUESTED, PASSWORD_RESET, PASSWORD_RESET_FAILED,
    ACCOUNT_SUSPENDED, ACCOUNT_REACTIVATED, ROLE_CHANGED, COACH_ASSIGNED, COACH_REMOVED,
    PROFILE_UPDATED
}
