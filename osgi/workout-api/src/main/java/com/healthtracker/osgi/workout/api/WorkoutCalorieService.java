package com.healthtracker.osgi.workout.api;

import java.time.LocalDate;

// OSGi service for other modules: the calories a user burned in all workouts of one day.
// It does not check who is logged in, so the caller must do that.
public interface WorkoutCalorieService {

    double caloriesBurned(long userId, LocalDate date);
}
