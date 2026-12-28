package com.healthtracker.osgi.workout.api;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Set;

// A routine to save (UC3.2)
public record RoutineRequest(String name, FitnessGoal goal, Difficulty difficulty, Set<DayOfWeek> restDays,
                             List<RoutineItemRequest> items) {
}
