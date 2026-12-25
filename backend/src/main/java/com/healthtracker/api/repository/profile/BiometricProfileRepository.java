package com.healthtracker.api.repository.profile;

import com.healthtracker.api.model.profile.BiometricProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BiometricProfileRepository extends JpaRepository<BiometricProfile, Long> {
    Optional<BiometricProfile> findByUserId(Long userId);
}
