package com.healthtracker.api.repository.nutrition;

import com.healthtracker.api.model.nutrition.DietProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DietProfileRepository extends JpaRepository<DietProfile, Long> {
    Optional<DietProfile> findByUserId(Long userId);
}
