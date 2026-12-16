package com.healthtracker.osgi.nutrition.api;

import java.time.LocalDate;
import java.util.List;

// OSGi service: everything Module 4 offers. Same use cases as the Spring Boot NutritionService.
// Methods that change the catalogue take the caller's role so the service can block non-admins.
public interface NutritionService {

    // UC4.1 Manage Food Catalogue (Admin)
    List<Food> getFoods(String search);
    Food getFood(long id);
    Food addFood(String role, Food food);
    Food updateFood(String role, long id, Food food);
    void deleteFood(String role, long id);

    // UC4.2 Search Food and Scale Servings
    Macros scaleFood(long foodId, double servings);

    // UC4.3 Set Diet Profile
    DietProfile getProfile(long userId);
    DietProfile saveProfile(long userId, DietProfile profile);

    // UC4.5 Check Allergen and Diet Conflict
    List<String> checkFood(long userId, long foodId);

    // UC4.4 Log Meal and View Calorie Balance
    MealLogResult logMeal(long userId, long foodId, double servings, MealType mealType,
                          LocalDate date, boolean confirmed);
    DaySummary getDay(long userId, LocalDate date);
    void deleteMeal(long userId, long mealId);

    // UC4.6 Generate Rule-Based Meal Plan
    MealPlan generateMealPlan(long userId);

    // UC4.7 View Macro Compliance and Gap Summary (member for self, coach for a member)
    ComplianceSummary getSummary(String callerRole, long callerId, long memberId, LocalDate from, LocalDate to);
}
