package com.healthtracker.api.service;

import com.healthtracker.api.dto.account.ResetPasswordRequest;
import com.healthtracker.api.model.AuditAction;
import com.healthtracker.api.model.PasswordResetCode;
import com.healthtracker.api.model.User;
import com.healthtracker.api.repository.PasswordResetCodeRepository;
import com.healthtracker.api.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDateTime;

// UC1.2 Reset Password with OTP
@Service
@RequiredArgsConstructor
public class PasswordResetService {
    static final int VALID_MINUTES = 10;
    static final int MAX_TRIES = 5;

    private final UserRepository userRepository;
    private final PasswordResetCodeRepository codeRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final AuditService auditService;
    private final SecureRandom random = new SecureRandom();

    // Says nothing when the email is unknown, so nobody can use this to find out who has an account.
    // shortcut: no limit on how often a code can be requested, add one before real emails are sent
    public void requestCode(String email) {
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null || user.isSuspended()) {
            return;
        }
        String code = String.format("%06d", random.nextInt(1_000_000));

        PasswordResetCode reset = codeRepository.findByUserId(user.getId()).orElseGet(PasswordResetCode::new);
        reset.setUser(user);
        reset.setCodeHash(passwordEncoder.encode(code));
        reset.setExpiresAt(LocalDateTime.now().plusMinutes(VALID_MINUTES));
        reset.setFailedTries(0);
        codeRepository.save(reset);

        emailService.send(email, "Your password reset code",
                "Your code is " + code + ". It works once and expires in " + VALID_MINUTES + " minutes.");
        auditService.record(AuditAction.PASSWORD_RESET_REQUESTED, email, email, "Code sent");
    }

    // Not @Transactional on purpose: a wrong try must stay counted even though we throw an error
    public void resetPassword(ResetPasswordRequest request) {
        AuthService.checkNewPassword(request.newPassword(), request.confirmPassword());

        User user = userRepository.findByEmail(request.email()).orElseThrow(this::badCode);
        PasswordResetCode reset = codeRepository.findByUserId(user.getId()).orElseThrow(this::badCode);

        if (reset.getFailedTries() >= MAX_TRIES || reset.getExpiresAt().isBefore(LocalDateTime.now())
                || user.isSuspended()) {
            auditService.record(AuditAction.PASSWORD_RESET_FAILED, user.getEmail(), user.getEmail(), "Code no longer valid");
            throw badCode();
        }
        if (request.code() == null || !passwordEncoder.matches(request.code(), reset.getCodeHash())) {
            reset.setFailedTries(reset.getFailedTries() + 1);
            codeRepository.save(reset);
            auditService.record(AuditAction.PASSWORD_RESET_FAILED, user.getEmail(), user.getEmail(),
                    "Wrong code, try " + reset.getFailedTries() + " of " + MAX_TRIES);
            throw badCode();
        }

        codeRepository.delete(reset); // single use
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        auditService.record(AuditAction.PASSWORD_RESET, user.getEmail(), user.getEmail(), "Password changed with a code");
    }

    private ResponseStatusException badCode() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "The code is wrong or has expired");
    }
}
