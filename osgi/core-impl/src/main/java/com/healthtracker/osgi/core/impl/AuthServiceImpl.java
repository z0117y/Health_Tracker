package com.healthtracker.osgi.core.impl;

import com.healthtracker.osgi.core.api.AuditAction;
import com.healthtracker.osgi.core.api.AuditService;
import com.healthtracker.osgi.core.api.AuthService;
import com.healthtracker.osgi.core.api.Roles;
import com.healthtracker.osgi.core.api.User;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

// Same login rules as the Spring Boot AuthService, without JWT:
// the console keeps one logged-in user instead of a token.
public class AuthServiceImpl implements AuthService {

    static final String ADMIN_CODE = "admin";   // same admin access code as the Spring Boot app

    static final int MIN_PASSWORD_LENGTH = 6;   // same as the Spring Boot app
    static final int CODE_VALID_MINUTES = 10;
    static final int CODE_MAX_TRIES = 5;

    private final UserStore store;
    private final PasswordHasher hasher;
    private final AuditService audit;
    private final EmailSender emails;
    private final SecureRandom random = new SecureRandom();
    private final Map<Long, ResetCode> resetCodes = new ConcurrentHashMap<>();
    private volatile User current;

    public AuthServiceImpl(UserStore store, PasswordHasher hasher, AuditService audit, EmailSender emails) {
        this.store = store;
        this.hasher = hasher;
        this.audit = audit;
        this.emails = emails;
    }

    // ---------- UC1.1 Log In ----------

    @Override
    public User login(String email, String password) {
        User user = checkPassword(email, password);
        if (Roles.ADMIN.equals(user.getRole())) {
            throw loginFailed(email, "Admin used the normal login", "Please use the admin login");
        }
        return logIn(user);
    }

    @Override
    public User adminLogin(String email, String password, String adminCode) {
        User user = checkPassword(email, password);
        if (!Roles.ADMIN.equals(user.getRole())) {
            throw loginFailed(email, "Not an admin", "Not authorized");
        }
        if (!ADMIN_CODE.equals(adminCode)) {
            throw loginFailed(email, "Wrong admin access code", "Invalid admin access code");
        }
        return logIn(user);
    }

    private User checkPassword(String email, String password) {
        User user = store.findByEmail(email).orElse(null);
        if (user == null || !hasher.matches(password, store.passwordHashOf(user.getId()))) {
            throw loginFailed(email, "Wrong email or password", "Invalid email or password");
        }
        return user;
    }

    private User logIn(User user) {
        // Checked after the password, so a stranger cannot find out that an account is suspended
        if (user.isSuspended()) {
            audit.record(AuditAction.LOGIN_BLOCKED, user.getEmail(), user.getEmail(), "Account is suspended");
            throw new SecurityException("Your account is suspended. Please contact an admin.");
        }
        user.setLastActive(LocalDateTime.now());
        audit.record(AuditAction.LOGIN, user.getEmail(), user.getEmail(), "Logged in as " + user.getRole());
        current = user;
        return user;
    }

    private SecurityException loginFailed(String email, String detail, String message) {
        audit.record(AuditAction.LOGIN_FAILED, email, email, detail);
        return new SecurityException(message);
    }

    // ---------- UC1.2 Reset Password with OTP ----------

    private static class ResetCode {
        final String hash;
        final LocalDateTime expiresAt;
        int failedTries;

        ResetCode(String hash, LocalDateTime expiresAt, int failedTries) {
            this.hash = hash;
            this.expiresAt = expiresAt;
            this.failedTries = failedTries;
        }
    }

    // shortcut: no limit on how often a code can be requested, add one before real emails are sent
    @Override
    public void requestPasswordReset(String email) {
        User user = store.findByEmail(email).orElse(null);
        if (user == null || user.isSuspended()) {
            return;
        }
        // A new code keeps the wrong tries until the old one expires, or asking again would give 5 more guesses
        ResetCode old = resetCodes.get(user.getId());
        int failedTries = old == null || old.expiresAt.isBefore(now()) ? 0 : old.failedTries;
        if (failedTries >= CODE_MAX_TRIES) {
            audit.record(AuditAction.PASSWORD_RESET_FAILED, user.getEmail(), user.getEmail(),
                    "No new code: too many wrong tries");
            return;
        }
        String code = String.format("%06d", random.nextInt(1_000_000));
        // A new code replaces the old one
        resetCodes.put(user.getId(), new ResetCode(hasher.hash(code), now().plusMinutes(CODE_VALID_MINUTES), failedTries));
        emails.send(user.getEmail(), "Your password reset code",
                "Your code is " + code + ". It works once and expires in " + CODE_VALID_MINUTES + " minutes.");
        audit.record(AuditAction.PASSWORD_RESET_REQUESTED, user.getEmail(), user.getEmail(), "Code sent");
    }

    @Override
    public void resetPassword(String email, String code, String newPassword, String confirmPassword) {
        checkNewPassword(newPassword, confirmPassword);
        User user = store.findByEmail(email).orElseThrow(this::badCode);
        ResetCode reset = resetCodes.get(user.getId());
        if (reset == null) {
            throw badCode();
        }
        if (reset.failedTries >= CODE_MAX_TRIES || reset.expiresAt.isBefore(now()) || user.isSuspended()) {
            audit.record(AuditAction.PASSWORD_RESET_FAILED, user.getEmail(), user.getEmail(), "Code no longer valid");
            throw badCode();
        }
        if (code == null || !hasher.matches(code, reset.hash)) {
            reset.failedTries++;
            audit.record(AuditAction.PASSWORD_RESET_FAILED, user.getEmail(), user.getEmail(),
                    "Wrong code, try " + reset.failedTries + " of " + CODE_MAX_TRIES);
            throw badCode();
        }
        resetCodes.remove(user.getId());   // single use
        store.setPasswordHash(user.getId(), hasher.hash(newPassword));
        audit.record(AuditAction.PASSWORD_RESET, user.getEmail(), user.getEmail(), "Password changed with a code");
    }

    // The tests replace this to check an expired code
    LocalDateTime now() {
        return LocalDateTime.now();
    }

    private IllegalArgumentException badCode() {
        return new IllegalArgumentException("The code is wrong or has expired");
    }

    static void checkNewPassword(String password, String confirmPassword) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters");
        }
        if (!password.equals(confirmPassword)) {
            throw new IllegalArgumentException("Passwords do not match");
        }
    }

    // ---------- Who is logged in ----------

    @Override
    public void logout() {
        current = null;
    }

    @Override
    public Optional<User> currentUser() {
        // If the user was suspended meanwhile, they are logged out
        if (current != null && current.isSuspended()) {
            current = null;
        }
        return Optional.ofNullable(current);
    }

    @Override
    public User requireLogin() {
        return currentUser().orElseThrow(() -> new SecurityException("Please log in first (ht:login <email> <password>)"));
    }

    @Override
    public User requireRole(String... roles) {
        User user = requireLogin();
        if (!Arrays.asList(roles).contains(user.getRole())) {
            throw new SecurityException("Only " + String.join(" or ", roles) + " can do this");
        }
        return user;
    }

    @Override
    public User requireAccessTo(long memberId) {
        User me = requireLogin();
        User member = store.findById(memberId).orElse(null);
        boolean allowed = me.getId() == memberId || Roles.ADMIN.equals(me.getRole())
                || (member != null && Roles.COACH.equals(me.getRole()) && member.isCoachedBy(me));
        if (!allowed) {
            throw new SecurityException("This member is not assigned to you");
        }
        if (member == null) {
            throw new IllegalArgumentException("Member " + memberId + " not found");
        }
        return member;
    }
}
