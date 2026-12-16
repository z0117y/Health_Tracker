package com.healthtracker.osgi.nutrition.impl;

import com.healthtracker.osgi.nutrition.api.*;

import java.util.ArrayList;
import java.util.List;

// UC4.6: builds a one-day meal plan with simple rules.
//  1. Split the daily calorie target: breakfast 25%, lunch 35%, dinner 30%, snack 10%.
//  2. For each meal, keep only foods of that meal that pass the allergen and diet check (UC4.5).
//  3. Pick the food whose servings land closest to that meal's calorie budget.
// Copied from the Spring Boot backend. Here it uses the two OSGi service interfaces.
public class MealPlanSelector {

    private final AllergenCheckerService allergenChecker;
    private final NutritionCalculatorService calculator;

    public MealPlanSelector(AllergenCheckerService allergenChecker, NutritionCalculatorService calculator) {
        this.allergenChecker = allergenChecker;
        this.calculator = calculator;
    }

    public static double shareOf(MealType meal) {
        return switch (meal) {
            case BREAKFAST -> 0.25;
            case LUNCH -> 0.35;
            case DINNER -> 0.30;
            case SNACK -> 0.10;
        };
    }

    public List<PlannedMeal> plan(int targetCalories, String allergies, DietType dietType,
                                  List<? extends FoodInfo> foods) {
        List<PlannedMeal> plan = new ArrayList<>();
        for (MealType meal : MealType.values()) {
            double budget = Math.round(targetCalories * shareOf(meal));
            PlannedMeal best = null;

            for (FoodInfo food : foods) {
                if (food.getCategory() != meal || food.getCalories() <= 0) {
                    continue;
                }
                if (!allergenChecker.isSafe(food, allergies, dietType)) {
                    continue;
                }
                double servings = servingsFor(budget, food.getCalories());
                Macros macros = calculator.scale(food, servings);
                if (best == null || distance(macros, budget) < distance(best.macros(), budget)) {
                    best = new PlannedMeal(meal, food.getId(), food.getName(), servings, budget, macros);
                }
            }

            if (best != null) {
                plan.add(best);
            }
        }
        return plan;
    }

    // Round to the nearest half serving, between 0.5 and 3 servings
    private double servingsFor(double budget, double caloriesPerServing) {
        double servings = Math.round(budget / caloriesPerServing * 2) / 2.0;
        return Math.max(0.5, Math.min(3, servings));
    }

    private double distance(Macros macros, double budget) {
        return Math.abs(macros.calories() - budget);
    }
}
