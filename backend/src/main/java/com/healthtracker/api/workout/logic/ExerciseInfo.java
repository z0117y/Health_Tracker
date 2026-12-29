package com.healthtracker.api.workout.logic;

// What the workout logic needs to know about an exercise.
// The Spring Boot Exercise entity implements this. In OSGi, a plain Exercise class can implement it too.
public interface ExerciseInfo {
    String getName();
    MuscleGroup getMuscleGroup();
    Equipment getEquipment();
    double getMet();   // energy cost of the exercise, e.g. 3.5
}
