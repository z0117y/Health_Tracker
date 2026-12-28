package com.healthtracker.osgi.nutrition.api;

import java.time.LocalDate;
import java.util.List;

// UC4.4: meals of one day, the calorie balance, and a status per nutrient
// (same UNDER / ON_TRACK / OVER rule as the summary).
public record DaySummary(LocalDate date, List<MealLog> meals, Macros eaten,
                         Macros target, double caloriesRemaining, List<MacroGap> status) {
}
