package com.healthtracker.api.dto.profile;

import java.time.LocalDate;

// waistCm and bodyFatPct are optional. No date means today.
public record MeasurementRequest(LocalDate measuredOn, double weightKg, Double waistCm, Double bodyFatPct) {
}
