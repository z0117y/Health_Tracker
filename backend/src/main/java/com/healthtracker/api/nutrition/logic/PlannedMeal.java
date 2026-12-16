package com.healthtracker.api.nutrition.logic;

// One line of a generated meal plan (UC4.6).
public record PlannedMeal(MealType mealType, Long foodId, String foodName,
                          double servings, double calorieBudget, Macros macros) {
}
