package com.healthtracker.osgi.workout.api;

// One exercise in a session to save (UC3.5). For cardio, use sets = 1 and reps = 1.
public record SessionEntryRequest(long exerciseId, int sets, int reps, double weightKg, int minutes) {
}
