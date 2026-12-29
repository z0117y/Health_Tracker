package com.healthtracker.api.repository.workout;

import com.healthtracker.api.model.workout.Routine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoutineRepository extends JpaRepository<Routine, Long> {
    // A user's own list, including the ones a coach assigned (UC3.2)
    List<Routine> findByUserIdOrderById(Long userId);

    // Starter routines belong to nobody (UC3.7)
    List<Routine> findByUserIsNullOrderById();

    // Does this member already have a copy of the coach's routine? (UC3.4)
    boolean existsByUserIdAndSourceRoutineId(Long userId, Long sourceRoutineId);
}
