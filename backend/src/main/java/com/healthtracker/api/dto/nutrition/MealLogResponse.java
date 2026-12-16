package com.healthtracker.api.dto.nutrition;

import com.healthtracker.api.model.nutrition.MealLog;

import java.util.List;

// logged = false means there were warnings and the member still needs to confirm (UC4.5).
public record MealLogResponse(boolean logged, List<String> warnings, MealLog meal) {
}
