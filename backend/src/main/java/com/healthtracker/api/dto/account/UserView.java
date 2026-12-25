package com.healthtracker.api.dto.account;

import com.healthtracker.api.model.User;

import java.time.LocalDateTime;

// What the pages may see about a user. The password hash is left out.
public record UserView(Long id, String firstName, String lastName, String email, String role, String status,
                       LocalDateTime lastActive, Long coachId, String coachName) {

    public static UserView of(User u) {
        User coach = u.getCoach();
        return new UserView(u.getId(), u.getFirstName(), u.getLastName(), u.getEmail(), u.getRole(), u.getStatus(),
                u.getLastActive(), coach == null ? null : coach.getId(), coach == null ? null : coach.fullName());
    }
}
