package com.healthtracker.api.dto.workout;

// One exercise in a SessionRequest (UC3.5). For cardio the pages send sets = 1 and reps = 1.
public record SessionEntryRequest(Long exerciseId, int sets, int reps, double weightKg, int minutes) {
}
