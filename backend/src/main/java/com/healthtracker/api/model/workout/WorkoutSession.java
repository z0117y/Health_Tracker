package com.healthtracker.api.model.workout;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.healthtracker.api.model.User;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// One workout a member did (UC3.5).
// The routine name is copied in as text, so deleting a routine never changes the history.
@Data
@Entity
@Table(name = "workout_sessions")
public class WorkoutSession {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore // never send the user (and password hash) back in JSON
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private LocalDate sessionDate;

    private String routineName; // optional
    private double bodyWeightKg;
    private double totalCalories;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "session_id", nullable = false)
    @OrderBy("id")
    private List<SessionEntry> entries = new ArrayList<>();
}
