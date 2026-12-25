package com.healthtracker.osgi.core.api;

import java.time.LocalDateTime;

// A user of Health Tracker. Same fields as the Spring Boot User entity, except the password:
// that stays inside core-impl, so other bundles never see it.
// Body details (height, weight...) are in the profile-api bundle.
public class User {
    private long id;
    private String email;
    private String firstName;
    private String lastName;
    private String role = Roles.MEMBER;
    private String status = "active";   // active or suspended
    private Long coachId;               // the coach assigned to this member (null = none)
    private LocalDateTime lastActive;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public boolean isSuspended() { return "suspended".equals(status); }
    public Long getCoachId() { return coachId; }
    public void setCoachId(Long coachId) { this.coachId = coachId; }
    public boolean isCoachedBy(User other) { return coachId != null && coachId == other.getId(); }
    public LocalDateTime getLastActive() { return lastActive; }
    public void setLastActive(LocalDateTime lastActive) { this.lastActive = lastActive; }

    public String fullName() {
        String name = ((firstName == null ? "" : firstName) + " " + (lastName == null ? "" : lastName)).trim();
        return name.isEmpty() ? email : name;
    }
}
