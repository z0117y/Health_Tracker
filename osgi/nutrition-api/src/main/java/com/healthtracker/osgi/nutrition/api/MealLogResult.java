package com.healthtracker.osgi.nutrition.api;

import java.util.List;

// logged = false means there were allergen/diet warnings and the member must confirm (UC4.5).
public record MealLogResult(boolean logged, List<String> warnings, MealLog meal) {
}
