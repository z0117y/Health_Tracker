package com.healthtracker.api.nutrition.logic;

import java.util.List;

// One meal of a generated meal plan (UC4.6): one or two foods, with the meal's
// calorie and protein budgets and the total of its foods.
public record PlannedMeal(MealType mealType, List<PlannedItem> items,
                          double calorieBudget, double proteinBudget, Macros macros) {
}
