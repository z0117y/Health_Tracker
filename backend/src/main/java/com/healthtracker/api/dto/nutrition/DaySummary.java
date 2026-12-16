package com.healthtracker.api.dto.nutrition;

import com.healthtracker.api.model.nutrition.MealLog;
import com.healthtracker.api.nutrition.logic.Macros;

import java.time.LocalDate;
import java.util.List;

// UC4.4: the meals of one day and the calorie balance (target minus eaten).
public record DaySummary(LocalDate date, List<MealLog> meals, Macros eaten,
                         Macros target, double caloriesRemaining) {
}
