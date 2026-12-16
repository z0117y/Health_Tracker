package com.healthtracker.api.nutrition.logic;

import java.util.ArrayList;
import java.util.List;

// UC4.5: checks a food against a member's allergies and diet type.
// Plain Java, no Spring, so it can become the OSGi AllergenCheckerService later.
public class AllergenChecker {

    // Returns a list of problems. An empty list means the food is safe.
    public List<String> check(FoodInfo food, String userAllergies, DietType dietType) {
        List<String> problems = new ArrayList<>();

        List<String> foodAllergens = split(food.getAllergens());
        for (String allergy : split(userAllergies)) {
            if (foodAllergens.contains(allergy)) {
                problems.add(food.getName() + " contains " + allergy + ", which you are allergic to");
            }
        }

        if (dietType == DietType.HALAL && !food.isHalal()) {
            problems.add(food.getName() + " is not halal");
        }
        if (dietType == DietType.VEGETARIAN && !food.isVegetarian()) {
            problems.add(food.getName() + " is not vegetarian");
        }
        return problems;
    }

    public boolean isSafe(FoodInfo food, String userAllergies, DietType dietType) {
        return check(food, userAllergies, dietType).isEmpty();
    }

    // "peanut, Dairy" -> [PEANUT, DAIRY]
    private List<String> split(String text) {
        List<String> result = new ArrayList<>();
        if (text == null) {
            return result;
        }
        for (String part : text.split(",")) {
            String clean = part.trim().toUpperCase();
            if (!clean.isEmpty()) {
                result.add(clean);
            }
        }
        return result;
    }
}
