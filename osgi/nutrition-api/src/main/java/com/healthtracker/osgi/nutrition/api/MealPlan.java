package com.healthtracker.osgi.nutrition.api;

import java.util.List;

// UC4.6: the generated plan for one day.
public record MealPlan(int targetCalories, int targetProtein, List<PlannedMeal> meals, Macros total) {
}
