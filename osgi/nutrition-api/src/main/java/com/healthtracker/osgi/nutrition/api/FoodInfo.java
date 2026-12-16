package com.healthtracker.osgi.nutrition.api;

// What the nutrition logic needs to know about a food.
// Same interface as the Spring Boot version. Here the plain Food class below implements it.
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
