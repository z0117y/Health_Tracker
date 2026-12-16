package com.healthtracker.osgi.nutrition.api;

import java.util.List;

// OSGi service: allergen and diet conflict check (UC4.5). Empty list = safe.
public interface AllergenCheckerService {
    List<String> check(FoodInfo food, String userAllergies, DietType dietType);
    boolean isSafe(FoodInfo food, String userAllergies, DietType dietType);
}
