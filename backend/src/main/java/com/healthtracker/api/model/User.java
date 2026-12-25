package com.healthtracker.api.model;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String email;

    @Column(name = "first_name")
    private String firstName;

    @Column(name = "last_name")
    private String lastName;

    @JsonIgnore // never send the password hash to the browser
    private String password;
    
    private String role = "USER"; // USER (a member), COACH or ADMIN
    
    private String status = "active"; // active or suspended

    // The coach an admin assigned to this member (null = no coach)
    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "coach_id")
    private User coach;
    
    private LocalDateTime lastActive;

    @JsonIgnore
    public boolean isSuspended() {
        return "suspended".equals(status);
    }

    public boolean isCoachedBy(User other) {
        return coach != null && coach.getId().equals(other.getId());
    }

    public String fullName() {
        String name = ((firstName == null ? "" : firstName) + " " + (lastName == null ? "" : lastName)).trim();
        return name.isEmpty() ? email : name;
    }
}
