package com.healthtracker.api.workout.logic;

// The muscle group an exercise trains (UC3.1). CARDIO has no weekly limit and needs no rest (UC3.3).
public enum MuscleGroup {
    CHEST,
    BACK,
    LEGS,
    SHOULDERS,
    ARMS,
    CORE,
    CARDIO
}
