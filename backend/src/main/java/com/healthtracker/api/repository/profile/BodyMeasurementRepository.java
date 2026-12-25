package com.healthtracker.api.repository.profile;

import com.healthtracker.api.model.profile.BodyMeasurement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface BodyMeasurementRepository extends JpaRepository<BodyMeasurement, Long> {

    // Oldest first, so the last one is the current weight
    List<BodyMeasurement> findByUserIdOrderByMeasuredOn(Long userId);

    Optional<BodyMeasurement> findByUserIdAndMeasuredOn(Long userId, LocalDate day);
}
