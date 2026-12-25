package com.healthtracker.api.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

// One line in the audit log (UC1.8). It keeps emails, not links to users,
// so a failed login with an unknown email can be stored too.
@Data
@Entity
@Table(name = "audit_logs")
public class AuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime createdAt;

    @Enumerated(EnumType.STRING)
    private AuditAction action;

    private String actorEmail; // who did it
    private String userEmail;  // whose account it is about
    private String detail;
}
