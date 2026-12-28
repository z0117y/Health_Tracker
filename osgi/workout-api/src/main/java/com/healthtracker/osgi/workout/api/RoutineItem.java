package com.healthtracker.osgi.workout.api;

import java.time.DayOfWeek;

// One exercise on one day of a routine, e.g. "Push Up on MONDAY, 3 sets of 10" (UC3.2)
public record RoutineItem(Exercise exercise, DayOfWeek day, int sets, int reps) {
}
