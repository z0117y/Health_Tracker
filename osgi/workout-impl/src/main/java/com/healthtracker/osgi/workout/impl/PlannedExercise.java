package com.healthtracker.osgi.workout.impl;

import com.healthtracker.osgi.workout.api.*;

import java.time.DayOfWeek;

// One exercise in a routine, e.g. "Push Up on MONDAY, 3 sets of 10" (UC3.2).
public record PlannedExercise(ExerciseInfo exercise, DayOfWeek day, int sets, int reps) {
}
