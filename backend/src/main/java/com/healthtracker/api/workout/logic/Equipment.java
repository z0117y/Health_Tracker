package com.healthtracker.api.workout.logic;

// What an exercise needs (UC3.1). BODYWEIGHT exercises are measured in reps, not in kg (UC3.6).
public enum Equipment {
    BODYWEIGHT,
    DUMBBELL,
    BARBELL,
    KETTLEBELL,
    MACHINE,
    OTHER
}
