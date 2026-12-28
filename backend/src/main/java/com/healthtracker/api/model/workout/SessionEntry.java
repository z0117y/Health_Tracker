package com.healthtracker.api.model.workout;

import jakarta.persistence.*;
import lombok.Data;

// One exercise done in a session, e.g. 3 sets of 10 with 60 kg in 20 minutes (UC3.5)
@Data
@Entity
@Table(name = "session_entries")
public class SessionEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "exercise_id", nullable = false)
    private Exercise exercise;

    private int sets;
    private int reps;
    private double weightKg;
    private int minutes;

    private double calories;
    private boolean newRecord; // worked out when the session was saved
}
