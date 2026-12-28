package com.healthtracker.api.dto.workout;

import com.healthtracker.api.workout.logic.Difficulty;
import com.healthtracker.api.workout.logic.FitnessGoal;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Set;

// Body of POST and PUT /api/workout/routines (UC3.2).
// confirmed = true means "save it anyway" after the user has seen the warnings (UC3.3).
public record RoutineRequest(String name, FitnessGoal goal, Difficulty difficulty, Set<DayOfWeek> restDays,
                             List<RoutineItemRequest> items, boolean confirmed) {
}
