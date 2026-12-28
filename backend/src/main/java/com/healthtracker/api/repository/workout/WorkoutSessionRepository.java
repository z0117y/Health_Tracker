package com.healthtracker.api.repository.workout;

import com.healthtracker.api.model.workout.WorkoutSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface WorkoutSessionRepository extends JpaRepository<WorkoutSession, Long> {
    // Newest first. The date has no time, so the id decides on the same day (UC3.5)
    List<WorkoutSession> findByUserIdOrderBySessionDateDescIdDesc(Long userId);

    // Used for the calories burned on one day
    List<WorkoutSession> findByUserIdAndSessionDate(Long userId, LocalDate date);
}
