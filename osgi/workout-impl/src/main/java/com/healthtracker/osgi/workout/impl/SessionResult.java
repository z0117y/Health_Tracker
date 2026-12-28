package com.healthtracker.osgi.workout.impl;

import java.time.LocalDate;
import java.util.List;

// One session, with only the entries of the exercise being analysed (UC3.6).
// The date has no time, so the id decides the order of two sessions on the same day.
public record SessionResult(Long sessionId, LocalDate date, List<EntryResult> entries) {
}
