package com.healthtracker.api.model.workout;

import jakarta.persistence.*;
import lombok.Data;

import java.time.DayOfWeek;

// One exercise on one day of a routine, e.g. "Push Up on MONDAY, 3 sets of 10" (UC3.2)
@Data
@Entity
@Table(name = "routine_items")
public class RoutineItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "exercise_id", nullable = false)
    private Exercise exercise;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DayOfWeek trainingDay;

    private int sets;
    private int reps;
}
