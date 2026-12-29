package com.healthtracker.osgi.workout.api;

import java.util.List;

// saved = false means there are errors to fix, or warnings the user still needs to confirm (UC3.3).
public record RoutineResult(boolean saved, List<String> errors, List<String> warnings, Routine routine) {
}
