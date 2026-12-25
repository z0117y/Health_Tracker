package com.healthtracker.api.service;

import com.healthtracker.api.model.AuditAction;
import com.healthtracker.api.model.AuditLog;
import com.healthtracker.api.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;

// UC1.8 View Audit Log. The other services call record() when something happens to an account.
@Service
@RequiredArgsConstructor
public class AuditService {
    // shortcut: only the newest 200 lines are shown, add paging when the log gets long
    private static final int MAX_LINES = 200;

    private final AuditLogRepository auditLogRepository;

    public void record(AuditAction action, String actorEmail, String userEmail, String detail) {
        AuditLog log = new AuditLog();
        log.setCreatedAt(LocalDateTime.now());
        log.setAction(action);
        log.setActorEmail(actorEmail);
        log.setUserEmail(userEmail);
        log.setDetail(detail);
        auditLogRepository.save(log);
    }

    public List<AuditLog> search(String email, AuditAction action) {
        return auditLogRepository.search(email == null ? "" : email.trim(),
                action == null ? EnumSet.allOf(AuditAction.class) : EnumSet.of(action),
                PageRequest.of(0, MAX_LINES));
    }
}
