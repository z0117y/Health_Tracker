package com.healthtracker.api.model.workout;

import com.healthtracker.api.workout.logic.*;
import jakarta.persistence.*;
import lombok.Data;

// One exercise in the catalogue (UC3.1)
@Data
@Entity
@Table(name = "exercises")
public class Exercise implements ExerciseInfo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MuscleGroup muscleGroup;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Difficulty difficulty;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Equipment equipment;

    private double met; // energy cost, used for the calories (UC3.5)
}
