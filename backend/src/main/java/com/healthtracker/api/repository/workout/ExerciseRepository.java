package com.healthtracker.api.repository.workout;

import com.healthtracker.api.model.workout.Exercise;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExerciseRepository extends JpaRepository<Exercise, Long> {
}
