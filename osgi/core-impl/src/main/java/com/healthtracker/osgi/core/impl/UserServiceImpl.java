package com.healthtracker.osgi.core.impl;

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

    public UserServiceImpl(UserStore store, PasswordHasher hasher, AuthService auth) {
        this.store = store;
        this.hasher = hasher;
        this.auth = auth;
    }

    @Override
    public User register(String firstName, String lastName, String email, String password, String confirmPassword) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            throw new IllegalArgumentException("Email and password are required");
        }
        if (!password.equals(confirmPassword)) {
            throw new IllegalArgumentException("Passwords do not match");
        }
        if (store.findByEmail(email).isPresent()) {
            throw new IllegalArgumentException("Email already exists");
        }
        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setEmail(email.trim());
        user.setRole(Roles.MEMBER);
        user.setStatus("active");
        user.setLastActive(LocalDateTime.now());
        return store.add(user, hasher.hash(password));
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

    @Override
    public void deleteUser(long id) {
        User admin = auth.requireRole(Roles.ADMIN);
        if (admin.getId() == id) {
            throw new IllegalArgumentException("You cannot delete your own account");
        }
        store.findById(id).orElseThrow(() -> new IllegalArgumentException("User " + id + " not found"));
        store.delete(id);
    }

    @Override
    public User setRole(long id, String role) {
        auth.requireRole(Roles.ADMIN);
        String newRole = role == null ? "" : role.toUpperCase();
        if (!Roles.isValid(newRole)) {
            throw new IllegalArgumentException("Role must be USER, COACH or ADMIN");
        }
        User user = store.findById(id).orElseThrow(() -> new IllegalArgumentException("User " + id + " not found"));
        user.setRole(newRole);
        return user;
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
