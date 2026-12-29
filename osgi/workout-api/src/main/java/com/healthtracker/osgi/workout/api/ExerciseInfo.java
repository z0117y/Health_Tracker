package com.healthtracker.osgi.workout.api;

// What the workout logic needs to know about an exercise.
// Exercise implements this, like the Exercise entity in Spring Boot.
public interface ExerciseInfo {
    String getName();
    MuscleGroup getMuscleGroup();
    Equipment getEquipment();
    double getMet();   // energy cost of the exercise, e.g. 3.5
}
