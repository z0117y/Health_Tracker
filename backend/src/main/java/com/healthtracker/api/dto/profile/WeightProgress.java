package com.healthtracker.api.dto.profile;

import java.time.LocalDate;

// Weight change in kg: a negative number means weight was lost
public record WeightProgress(int entries, LocalDate firstDate, LocalDate latestDate, double latestWeightKg,
                             double changeSinceFirst, double changeSincePrevious) {
}
