package com.healthtracker.api.dto.workout;

import com.healthtracker.api.model.workout.Routine;

import java.util.List;

// saved = false means there are errors to fix, or warnings the user still needs to confirm (UC3.3).
public record RoutineResult(boolean saved, List<String> errors, List<String> warnings, Routine routine) {
}
