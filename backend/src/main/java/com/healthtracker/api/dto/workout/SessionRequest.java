package com.healthtracker.api.dto.workout;

import java.time.LocalDate;
import java.util.List;

// Body of POST /api/workout/sessions (UC3.5).
// sessionDate is optional (today if empty). bodyWeightKg is optional (taken from the biometric profile).
public record SessionRequest(LocalDate sessionDate, String routineName, Double bodyWeightKg,
                             List<SessionEntryRequest> entries) {
}
