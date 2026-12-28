package com.healthtracker.osgi.core.impl;

import com.healthtracker.osgi.core.api.AuditAction;
import com.healthtracker.osgi.core.api.AuditService;
import com.healthtracker.osgi.core.api.AuthService;
import com.healthtracker.osgi.core.api.Roles;
import com.healthtracker.osgi.core.api.User;
import com.healthtracker.osgi.core.api.UserService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

// Same rules as Spring Boot AuthService.register and AdminService.
public class UserServiceImpl implements UserService {

    private final UserStore store;
    private final PasswordHasher hasher;
    private final AuthService auth;
    private final AuditService audit;

    public UserServiceImpl(UserStore store, PasswordHasher hasher, AuthService auth, AuditService audit) {
        this.store = store;
        this.hasher = hasher;
        this.auth = auth;
        this.audit = audit;
    }

    @Override
    public User register(String firstName, String lastName, String email, String password, String confirmPassword) {
        if (isBlank(firstName) || isBlank(lastName) || isBlank(email)) {
            throw new IllegalArgumentException("Name and email are required");
        }
        AuthServiceImpl.checkNewPassword(password, confirmPassword);
        String cleanEmail = email.trim();
        if (store.findByEmail(cleanEmail).isPresent()) {
            throw new IllegalArgumentException("Email already exists");
        }
        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setEmail(cleanEmail);
        user.setRole(Roles.MEMBER);
        user.setStatus("active");
        user.setLastActive(LocalDateTime.now());
        store.add(user, hasher.hash(password));
        audit.record(AuditAction.REGISTER, user.getEmail(), user.getEmail(), "New member");
        return user;
    }

    @Override
    public Optional<User> findById(long id) {
        return store.findById(id);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return store.findByEmail(email);
    }

    @Override
    public List<User> getAllUsers() {
        auth.requireRole(Roles.ADMIN);
        return store.findAll();
    }

    // ---------- UC1.7 Suspend or Reactivate Account ----------

    @Override
    public User suspend(long id) {
        User admin = auth.requireRole(Roles.ADMIN);
        User user = findNonAdmin(id);
        user.setStatus("suspended");
        audit.record(AuditAction.ACCOUNT_SUSPENDED, admin.getEmail(), user.getEmail(), "Account suspended");
        return user;
    }

    @Override
    public User reactivate(long id) {
        User admin = auth.requireRole(Roles.ADMIN);
        User user = findNonAdmin(id);
        user.setStatus("active");
        audit.record(AuditAction.ACCOUNT_REACTIVATED, admin.getEmail(), user.getEmail(), "Account reactivated");
        return user;
    }

    // ---------- UC1.6 Manage Roles and Coach Assignment ----------

    @Override
    public User setRole(long id, String role) {
        User admin = auth.requireRole(Roles.ADMIN);
        String newRole = role == null ? "" : role.toUpperCase();
        if (!Roles.isValid(newRole)) {
            throw new IllegalArgumentException("Role must be USER, COACH or ADMIN");
        }
        User user = findNonAdmin(id);
        String oldRole = user.getRole();
        if (newRole.equals(oldRole)) {
            return user;
        }
        if (Roles.ADMIN.equals(newRole) && user.isSuspended()) {   // admins cannot be reactivated later
            throw new IllegalArgumentException("Reactivate this account before making it an admin");
        }
        // Only members have a coach, and only coaches have members
        user.setCoachId(null);
        getMembersOf(id).forEach(member -> member.setCoachId(null));
        user.setRole(newRole);
        audit.record(AuditAction.ROLE_CHANGED, admin.getEmail(), user.getEmail(), oldRole + " to " + newRole);
        return user;
    }

    @Override
    public User assignCoach(long memberId, Long coachId) {
        User admin = auth.requireRole(Roles.ADMIN);
        User member = find(memberId);
        if (!Roles.MEMBER.equals(member.getRole())) {
            throw new IllegalArgumentException("Only a member can have a coach");
        }
        if (coachId == null) {
            member.setCoachId(null);
            audit.record(AuditAction.COACH_REMOVED, admin.getEmail(), member.getEmail(), "Coach removed");
            return member;
        }
        User coach = find(coachId);
        if (!Roles.COACH.equals(coach.getRole()) || coach.isSuspended()) {
            throw new IllegalArgumentException("Please choose an active coach");
        }
        member.setCoachId(coachId);
        audit.record(AuditAction.COACH_ASSIGNED, admin.getEmail(), member.getEmail(), "Coach: " + coach.getEmail());
        return member;
    }

    @Override
    public List<User> getMembersOf(long coachId) {
        return store.findAll().stream().filter(u -> u.getCoachId() != null && u.getCoachId() == coachId).toList();
    }

    private User find(long id) {
        return store.findById(id).orElseThrow(() -> new IllegalArgumentException("User " + id + " not found"));
    }

    private User findNonAdmin(long id) {
        User user = find(id);
        if (Roles.ADMIN.equals(user.getRole())) {
            throw new IllegalArgumentException("Admin accounts cannot be changed");
        }
        return user;
    }

    private boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    // Same as the Spring Boot app: there is always an admin@admin.com account (password "admin")
    void createDefaultAdmin() {
        if (store.findByEmail("admin@admin.com").isEmpty()) {
            User admin = new User();
            admin.setEmail("admin@admin.com");
            admin.setFirstName("Admin");
            admin.setRole(Roles.ADMIN);
            admin.setStatus("active");
            admin.setLastActive(LocalDateTime.now());
            store.add(admin, hasher.hash("admin"));
        }
    }
}
