package com.healthtracker.api.nutrition.logic;

// One food in a planned meal, e.g. "Grilled Salmon x 1" (UC4.6).
public record PlannedItem(Long foodId, String foodName, double servings, Macros macros) {
}
