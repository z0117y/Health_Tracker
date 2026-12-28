package com.healthtracker.api.dto.profile;

import com.healthtracker.api.profile.logic.ActivityLevel;
import com.healthtracker.api.profile.logic.Gender;

import java.time.LocalDate;

public record BiometricsRequest(double heightCm, double weightKg, LocalDate birthDate,
                                Gender gender, ActivityLevel activityLevel) {
}
