package com.healthtracker.osgi.nutrition.api;

import java.time.LocalDate;

// One food a member ate (UC4.4). Nutrition is copied in when logged.
public record MealLog(long id, long userId, long foodId, String foodName, MealType mealType,
                      double servings, LocalDate logDate, Macros macros) {
}
