package com.healthtracker.osgi.workout.api;

// One exercise done in a session (UC3.5). newRecord was worked out when the session was saved.
public record SessionEntry(Exercise exercise, int sets, int reps, double weightKg, int minutes,
                           double calories, boolean newRecord) {
}
