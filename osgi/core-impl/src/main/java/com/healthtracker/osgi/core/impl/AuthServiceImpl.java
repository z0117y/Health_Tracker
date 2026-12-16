package com.healthtracker.osgi.core.impl;

import com.healthtracker.osgi.core.api.AuthService;
import com.healthtracker.osgi.core.api.Roles;
import com.healthtracker.osgi.core.api.User;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Optional;

// Same login rules as the Spring Boot AuthService, without JWT:
// the console keeps one logged-in user instead of a token.
public class AuthServiceImpl implements AuthService {

    static final String ADMIN_CODE = "admin";   // same admin access code as the Spring Boot app

    private final UserStore store;
    private final PasswordHasher hasher;
    private volatile User current;

    public AuthServiceImpl(UserStore store, PasswordHasher hasher) {
        this.store = store;
        this.hasher = hasher;
    }

    @Override
    public User login(String email, String password) {
        User user = store.findByEmail(email)
                .orElseThrow(() -> new SecurityException("Invalid credentials"));
        if (!hasher.matches(password, store.passwordHashOf(user.getId()))) {
            throw new SecurityException("Invalid credentials");
        }
        if (!"active".equals(user.getStatus())) {
            throw new SecurityException("This account is not active");
        }
        user.setLastActive(LocalDateTime.now());
        current = user;
        return user;
    }

    @Override
    public User adminLogin(String email, String password, String adminCode) {
        User user = store.findByEmail(email)
                .orElseThrow(() -> new SecurityException("Invalid credentials"));
        if (!Roles.ADMIN.equals(user.getRole())) {
            throw new SecurityException("Not authorized");
        }
        if (!ADMIN_CODE.equals(adminCode)) {
            throw new SecurityException("Invalid admin access code");
        }
        return login(email, password);
    }

    @Override
    public void logout() {
        current = null;
    }

    @Override
    public Optional<User> currentUser() {
        // If the user was deleted meanwhile, they are logged out
        if (current != null && store.findById(current.getId()).isEmpty()) {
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
}
