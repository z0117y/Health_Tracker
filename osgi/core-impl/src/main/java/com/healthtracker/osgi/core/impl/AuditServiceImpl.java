package com.healthtracker.osgi.core.impl;

import com.healthtracker.osgi.core.api.AuditAction;
import com.healthtracker.osgi.core.api.AuditEntry;
import com.healthtracker.osgi.core.api.AuditService;
import com.healthtracker.osgi.core.api.AuthService;
import com.healthtracker.osgi.core.api.Roles;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;

// In-memory audit log, newest first (the Spring Boot app uses the audit_logs table)
public class AuditServiceImpl implements AuditService {

    private final ConcurrentLinkedDeque<AuditEntry> entries = new ConcurrentLinkedDeque<>();
    private AuthService auth;

    // Set after creation, because AuthServiceImpl also needs this log
    void setAuth(AuthService auth) {
        this.auth = auth;
    }

    @Override
    public void record(AuditAction action, String actorEmail, String userEmail, String detail) {
        entries.addFirst(new AuditEntry(LocalDateTime.now(), action, orEmpty(actorEmail), orEmpty(userEmail), detail));
    }

    // A failed login can come without an email
    private String orEmpty(String email) {
        return email == null ? "" : email;
    }

    @Override
    public List<AuditEntry> search(String email, AuditAction action) {
        auth.requireRole(Roles.ADMIN);
        String text = email == null ? "" : email.toLowerCase();
        return entries.stream()
                .filter(e -> action == null || e.action() == action)
                .filter(e -> e.userEmail().toLowerCase().contains(text) || e.actorEmail().toLowerCase().contains(text))
                .toList();
    }
}
