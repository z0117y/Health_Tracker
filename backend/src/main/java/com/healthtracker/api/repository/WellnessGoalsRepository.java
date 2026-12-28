package com.healthtracker.api.repository;

import com.healthtracker.api.model.WellnessGoals;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WellnessGoalsRepository extends JpaRepository<WellnessGoals, Long> {
}
