package com.healthtracker.osgi.workout.api;

import java.time.DayOfWeek;

// One exercise in a RoutineRequest (UC3.2)
public record RoutineItemRequest(long exerciseId, DayOfWeek day, int sets, int reps) {
}
