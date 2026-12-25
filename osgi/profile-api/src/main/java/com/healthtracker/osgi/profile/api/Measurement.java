package com.healthtracker.osgi.profile.api;

import java.time.LocalDate;

// One line of the measurement history (UC1.4). waistCm and bodyFatPct are optional (null).
public record Measurement(LocalDate measuredOn, double weightKg, Double waistCm, Double bodyFatPct) {
}
