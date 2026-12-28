package com.healthtracker.api.dto.workout;

import java.time.DayOfWeek;

// One exercise in a RoutineRequest (UC3.2)
public record RoutineItemRequest(Long exerciseId, DayOfWeek trainingDay, int sets, int reps) {
}
