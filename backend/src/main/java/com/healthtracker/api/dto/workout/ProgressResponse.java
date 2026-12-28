package com.healthtracker.api.dto.workout;

import com.healthtracker.api.model.workout.Exercise;
import com.healthtracker.api.workout.logic.ExerciseProgress;

import java.util.List;

// UC3.6: best results, trend and tip of one exercise, and its sessions from oldest to newest.
public record ProgressResponse(Exercise exercise, ExerciseProgress progress, List<ProgressPoint> history) {
}
