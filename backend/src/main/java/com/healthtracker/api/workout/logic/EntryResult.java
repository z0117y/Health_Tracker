package com.healthtracker.api.workout.logic;

// What was done in one row of a session, e.g. 3 sets of 10 with 60 kg in 20 minutes (UC3.5).
public record EntryResult(int sets, int reps, double weightKg, int minutes) {
}
