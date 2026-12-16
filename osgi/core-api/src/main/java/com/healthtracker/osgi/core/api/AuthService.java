package com.healthtracker.osgi.core.api;

import java.util.Optional;

// OSGi service: log in and find out who is logged in.
// Any module bundle can use this to get the current user and check their role.
// The OSGi demo runs in one console, so there is one "current user" at a time.
public interface AuthService {

    // Throws SecurityException("Invalid credentials") on a wrong email or password
    User login(String email, String password);

    // Same as Spring Boot: user must be ADMIN and give the admin access code
    User adminLogin(String email, String password, String adminCode);

    void logout();

    Optional<User> currentUser();

    // Returns the current user, or throws SecurityException("Please log in first")
    User requireLogin();

    // Returns the current user if they have one of these roles, otherwise throws SecurityException
    User requireRole(String... roles);
}
