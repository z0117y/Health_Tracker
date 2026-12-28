package com.healthtracker.api.dto.nutrition;

import com.healthtracker.api.nutrition.logic.Macros;
import com.healthtracker.api.nutrition.logic.PlannedMeal;

import java.util.List;

// UC4.6: the generated plan for one day.
public record MealPlanResponse(int targetCalories, int targetProtein, List<PlannedMeal> meals, Macros total) {
}
