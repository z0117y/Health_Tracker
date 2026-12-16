package com.healthtracker.osgi.nutrition.impl;

import com.healthtracker.osgi.nutrition.api.*;

import java.util.ArrayList;
import java.util.List;

// Copied from the Spring Boot backend (nutrition/logic). Only the package line and
// "implements NutritionCalculatorService" were added.
public class NutritionCalculator implements NutritionCalculatorService {

    // UC4.2: nutrition of a food for a number of servings (e.g. 1.5 servings)
    public Macros scale(FoodInfo food, double servings) {
        if (servings <= 0) {
            throw new IllegalArgumentException("Servings must be more than 0");
        }
        Macros perServing = new Macros(food.getCalories(), food.getProtein(), food.getCarbs(), food.getFat());
        return perServing.times(servings);
    }

    // Add up a list of macros, e.g. every meal eaten in a day (UC4.4)
    public Macros total(List<Macros> items) {
        Macros sum = Macros.ZERO;
        for (Macros m : items) {
            sum = sum.plus(m);
        }
        return sum.times(1); // times(1) just rounds the result
    }

    // UC4.7: compare what was eaten with the targets, one row per nutrient
    public List<MacroGap> compare(Macros actual, Macros target) {
        List<MacroGap> gaps = new ArrayList<>();
        gaps.add(gap("Calories", target.calories(), actual.calories()));
        gaps.add(gap("Protein", target.protein(), actual.protein()));
        gaps.add(gap("Carbs", target.carbs(), actual.carbs()));
        gaps.add(gap("Fat", target.fat(), actual.fat()));
        return gaps;
    }

    private MacroGap gap(String nutrient, double target, double actual) {
        int percent = target > 0 ? (int) Math.round(actual * 100 / target) : 0;
        String status;
        if (percent < 90) {
            status = "UNDER";
        } else if (percent <= 110) {
            status = "ON_TRACK";
        } else {
            status = "OVER";
        }
        return new MacroGap(nutrient, target, actual, Macros.round(target - actual), percent, status);
    }
}
