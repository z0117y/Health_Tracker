package com.healthtracker.api.workout.logic;

// Progress of one exercise (UC3.6).
// best is in minutes (cardio), reps (bodyweight) or kg (everything else).
// bestOneRepMax is 0 for cardio and bodyweight. tip is empty when there is not enough data.
public record ExerciseProgress(double best, double bestOneRepMax, Trend trend, String tip) {
}
