package com.healthtracker.osgi.profile.api;

import java.time.LocalDate;

// weightKg and the calculated values are null when all measurements were deleted
public record Biometrics(double heightCm, Double weightKg, LocalDate birthDate, int age,
                         Gender gender, ActivityLevel activityLevel,
                         Double bmi, String bmiCategory, Integer bmr, Integer tdee) {
}
