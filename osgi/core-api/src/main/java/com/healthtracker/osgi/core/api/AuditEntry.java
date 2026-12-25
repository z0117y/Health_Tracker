package com.healthtracker.osgi.core.api;

import java.time.LocalDateTime;

// One line in the audit log: who (actorEmail) did what to whose account (userEmail)
public record AuditEntry(LocalDateTime createdAt, AuditAction action, String actorEmail, String userEmail,
                         String detail) {
}
