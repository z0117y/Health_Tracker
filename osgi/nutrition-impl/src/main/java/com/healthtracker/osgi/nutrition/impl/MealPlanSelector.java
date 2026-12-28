package com.healthtracker.osgi.nutrition.impl;

import com.healthtracker.osgi.nutrition.api.*;

import java.util.ArrayList;
import java.util.List;

// UC4.6: builds a one-day meal plan with simple rules.
//  1. Split the daily calorie and protein targets: breakfast 25%, lunch 35%, dinner 30%, snack 10%.
//  2. For each meal, keep only foods of that meal that pass the allergen and diet check (UC4.5).
//  3. Try each safe food alone, and each pair of safe foods, at 0.5 to 3 servings.
//  4. Pick the choice closest to BOTH the meal's calorie budget and its protein budget.
//     Closeness = calorie miss / calorie budget + protein miss / protein budget.
//     On a tie, the earlier choice in the food list wins, so the same profile always gets the same plan.
// Copied from the Spring Boot backend. Here it uses the two OSGi service interfaces.
public class MealPlanSelector {

    private static final double[] SERVINGS = {0.5, 1, 1.5, 2, 2.5, 3};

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

    public List<PlannedMeal> plan(int targetCalories, int targetProtein, String allergies, DietType dietType,
                                  List<? extends FoodInfo> foods) {
        List<PlannedMeal> plan = new ArrayList<>();
        for (MealType meal : MealType.values()) {
            double calorieBudget = Math.round(targetCalories * shareOf(meal));
            double proteinBudget = Macros.round(targetProtein * shareOf(meal));

            // Safe foods for this meal
            List<FoodInfo> safe = new ArrayList<>();
            for (FoodInfo food : foods) {
                if (food.getCategory() == meal && food.getCalories() > 0
                        && allergenChecker.isSafe(food, allergies, dietType)) {
                    safe.add(food);
                }
            }

            PlannedMeal best = null;
            double bestScore = Double.MAX_VALUE;
            for (int i = 0; i < safe.size(); i++) {
                for (double s1 : SERVINGS) {
                    PlannedItem first = item(safe.get(i), s1);
                    // the food alone
                    double score = score(first.macros(), calorieBudget, proteinBudget);
                    if (score < bestScore) {
                        bestScore = score;
                        best = new PlannedMeal(meal, List.of(first), calorieBudget, proteinBudget, first.macros());
                    }
                    // the food with a second one
                    for (int j = i + 1; j < safe.size(); j++) {
                        for (double s2 : SERVINGS) {
                            PlannedItem second = item(safe.get(j), s2);
                            Macros both = calculator.total(List.of(first.macros(), second.macros()));
                            score = score(both, calorieBudget, proteinBudget);
                            if (score < bestScore) {
                                bestScore = score;
                                best = new PlannedMeal(meal, List.of(first, second), calorieBudget, proteinBudget, both);
                            }
                        }
                    }
                }
            }

            if (best != null) {
                plan.add(best);
            }
        }
        return plan;
    }

    private PlannedItem item(FoodInfo food, double servings) {
        return new PlannedItem(food.getId(), food.getName(), servings, calculator.scale(food, servings));
    }

    // 0 = exact match on calories and protein. Lower is better.
    private double score(Macros macros, double calorieBudget, double proteinBudget) {
        double score = Math.abs(macros.calories() - calorieBudget) / calorieBudget;
        if (proteinBudget > 0) {
            score += Math.abs(macros.protein() - proteinBudget) / proteinBudget;
        }
        return score;
    }
}
