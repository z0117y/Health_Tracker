package com.healthtracker.api.dto.workout;

import java.time.LocalDate;

// One session in the volume chart (UC3.6)
public record ProgressPoint(Long sessionId, LocalDate sessionDate, double volume) {
}
