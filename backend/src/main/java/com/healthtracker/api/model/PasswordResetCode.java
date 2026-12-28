package com.healthtracker.api.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

// The one-time code for a password reset (UC1.2). One per user: a new request replaces the old code.
@Data
@Entity
@Table(name = "password_reset_codes")
public class PasswordResetCode {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "user_id", unique = true, nullable = false)
    private User user;

    private String codeHash; // hashed like a password, so the database never shows the code
    private LocalDateTime expiresAt;
    private int failedTries;
}
