package com.healthtracker.api.dto.profile;

import com.healthtracker.api.model.profile.BodyMeasurement;

import java.util.List;

// measurements: oldest first. progress is null when there are none.
public record MeasurementHistory(List<BodyMeasurement> measurements, WeightProgress progress) {
}
