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

    // Admin only. A suspended user cannot log in, and is logged out at once. Users are never deleted.
    User suspend(long id);

    User reactivate(long id);

    // Admin only: e.g. make a user a COACH. A coach who gets another role loses their members.
    User setRole(long id, String role);

    // Admin only. coachId = null removes the coach.
    User assignCoach(long memberId, Long coachId);

    // The members assigned to a coach
    List<User> getMembersOf(long coachId);
}
