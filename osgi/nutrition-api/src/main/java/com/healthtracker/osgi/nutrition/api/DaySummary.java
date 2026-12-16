package com.healthtracker.osgi.nutrition.api;

import java.time.LocalDate;
import java.util.List;

// UC4.4: meals of one day and the calorie balance.
public record DaySummary(LocalDate date, List<MealLog> meals, Macros eaten,
                         Macros target, double caloriesRemaining) {
}
