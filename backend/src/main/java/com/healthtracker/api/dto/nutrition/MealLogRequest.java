package com.healthtracker.api.dto.nutrition;

import com.healthtracker.api.nutrition.logic.MealType;

import java.time.LocalDate;

// Body of POST /api/nutrition/meals (UC4.4).
// date is optional (today if empty).
// confirmed = true means "log it anyway" after the member has seen an allergen/diet warning.
public record MealLogRequest(Long foodId, double servings, MealType mealType,
                             LocalDate date, boolean confirmed) {
}
