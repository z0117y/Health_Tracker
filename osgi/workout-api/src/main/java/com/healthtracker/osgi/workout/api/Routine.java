package com.healthtracker.osgi.workout.api;

import java.time.DayOfWeek;
import java.util.List;

// A weekly workout routine (UC3.2).
// userId is null for a starter routine. coachName and sourceRoutineId are null unless a coach assigned it (UC3.4).
public record Routine(long id, Long userId, String name, FitnessGoal goal, Difficulty difficulty,
                      List<DayOfWeek> restDays, List<RoutineItem> items, String coachName, Long sourceRoutineId) {
}
