package com.healthtracker.osgi.nutrition.api;

import java.util.List;

// OSGi service: calorie and macro maths (UC4.2, UC4.7).
public interface NutritionCalculatorService {
    Macros scale(FoodInfo food, double servings);
    Macros total(List<Macros> items);
    List<MacroGap> compare(Macros actual, Macros target);
}
