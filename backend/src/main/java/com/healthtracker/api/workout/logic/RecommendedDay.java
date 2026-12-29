package com.healthtracker.api.workout.logic;

import java.time.DayOfWeek;

// One recommendation (UC3.7): the best day of a routine, how long its muscles have rested, and why it was chosen.
// daysRested is at most 7 (fully rested). The reason has the real number of days.
public record RecommendedDay(Long routineId, String routineName, Difficulty difficulty, DayOfWeek day,
                             int daysRested, String reason) {
}
