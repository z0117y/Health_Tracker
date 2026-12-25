package com.healthtracker.api.dto.profile;

import com.healthtracker.api.profile.logic.ActivityLevel;
import com.healthtracker.api.profile.logic.Gender;

import java.time.LocalDate;

// weightKg and the calculated values are null when all measurements were deleted
public record BiometricsView(double heightCm, Double weightKg, LocalDate birthDate, int age,
                             Gender gender, ActivityLevel activityLevel,
                             Double bmi, String bmiCategory, Integer bmr, Integer tdee) {
}
