package com.healthtracker.osgi.workout.api;

import java.time.LocalDate;
import java.util.List;

// One workout a member did (UC3.5)
public record WorkoutSession(long id, long userId, LocalDate date, double bodyWeightKg, double totalCalories,
                             List<SessionEntry> entries) {
}
