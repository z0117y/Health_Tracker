package com.healthtracker.osgi.workout.api;

import java.time.LocalDate;

// The volume of one session (UC3.6)
public record ProgressPoint(long sessionId, LocalDate date, double volume) {
}
