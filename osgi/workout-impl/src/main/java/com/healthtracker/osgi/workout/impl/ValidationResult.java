package com.healthtracker.osgi.workout.impl;

import java.util.List;

// Result of checking a routine (UC3.3).
// A routine with errors is never saved. One with only warnings is saved after the user confirms.
public record ValidationResult(List<String> errors, List<String> warnings) {
}
