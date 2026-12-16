package com.healthtracker.api.nutrition.logic;

// What the nutrition logic needs to know about a food.
// The Spring Boot Food entity implements this. In OSGi, a plain Food class can implement it too.
public interface FoodInfo {
    Long getId();
    String getName();
    double getCalories();   // per serving
    double getProtein();
    double getCarbs();
    double getFat();
    String getAllergens();  // comma separated, e.g. "PEANUT,DAIRY"
    boolean isHalal();
    boolean isVegetarian();
    MealType getCategory();
}
