package com.healthtracker.osgi.core.api;

import java.util.List;
import java.util.Optional;

// OSGi service: manage users. Mirrors the Spring Boot AuthService.register and AdminService.
public interface UserService {

    // Same rules as Spring Boot: passwords must match, email must be new, new users get role USER
    User register(String firstName, String lastName, String email, String password, String confirmPassword);

    Optional<User> findById(long id);

    Optional<User> findByEmail(String email);

    // Admin only (the logged-in user must be ADMIN)
    List<User> getAllUsers();

    void deleteUser(long id);

    // Admin only: e.g. make a user a COACH
    User setRole(long id, String role);
}
