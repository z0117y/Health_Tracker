package com.healthtracker.osgi.core.api;

import java.util.List;

// OSGi service: the audit log (UC1.8). Any module bundle can add a line.
public interface AuditService {

    void record(AuditAction action, String actorEmail, String userEmail, String detail);

    // Admin only. Newest first. Use null for "any email" or "any action".
    List<AuditEntry> search(String email, AuditAction action);
}
