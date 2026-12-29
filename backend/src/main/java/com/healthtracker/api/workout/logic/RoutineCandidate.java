package com.healthtracker.api.workout.logic;

import java.util.List;

// A routine that could be recommended: a starter routine or one of the member's own (UC3.7).
public record RoutineCandidate(Long id, String name, FitnessGoal goal, Difficulty difficulty,
                               List<PlannedExercise> items) {
}
