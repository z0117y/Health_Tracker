package com.healthtracker.osgi.nutrition.impl;

import com.healthtracker.osgi.nutrition.api.Food;
import com.healthtracker.osgi.nutrition.api.MealType;

import java.util.List;

import static com.healthtracker.osgi.nutrition.api.MealType.*;

// The same 20 starter foods as backend/src/main/resources/data-nutrition.sql
final class SeedFoods {

    private SeedFoods() {
    }

    static List<Food> all() {
        return List.of(
            f("Oatmeal", 40, "g", 150, 5, 27, 3, "GLUTEN", true, true, BREAKFAST),
            f("Boiled Egg", 1, "piece", 78, 6, 0.6, 5, "EGG", true, true, BREAKFAST),
            f("Wholemeal Bread", 2, "slice", 160, 8, 28, 2, "GLUTEN", true, true, BREAKFAST),
            f("Roti Canai", 1, "piece", 300, 6, 38, 14, "GLUTEN,DAIRY", true, true, BREAKFAST),
            f("Nasi Lemak", 1, "plate", 400, 10, 55, 16, "PEANUT,FISH,EGG", true, false, BREAKFAST),
            f("Greek Yogurt", 150, "g", 130, 15, 6, 5, "DAIRY", true, true, BREAKFAST),
            f("Chicken Rice", 1, "plate", 600, 30, 75, 18, "SOY", true, false, LUNCH),
            f("Nasi Goreng Kampung", 1, "plate", 650, 20, 80, 25, "FISH,EGG", true, false, LUNCH),
            f("Grilled Chicken Breast", 100, "g", 165, 31, 0, 3.6, "", true, false, LUNCH),
            f("White Rice", 1, "cup", 205, 4, 45, 0.4, "", true, true, LUNCH),
            f("Mixed Vegetable Stir Fry", 1, "plate", 180, 5, 20, 9, "SOY", true, true, LUNCH),
            f("Grilled Salmon", 100, "g", 208, 20, 0, 13, "FISH", true, false, DINNER),
            f("Tofu with Vegetables", 1, "plate", 220, 14, 12, 13, "SOY", true, true, DINNER),
            f("Pork Fried Rice", 1, "plate", 620, 22, 78, 24, "EGG,SOY", false, false, DINNER),
            f("Prawn Noodle Soup", 1, "bowl", 450, 22, 60, 12, "SHELLFISH,GLUTEN", true, false, DINNER),
            f("Brown Rice", 1, "cup", 215, 5, 45, 1.8, "", true, true, DINNER),
            f("Banana", 1, "piece", 105, 1.3, 27, 0.4, "", true, true, SNACK),
            f("Apple", 1, "piece", 95, 0.5, 25, 0.3, "", true, true, SNACK),
            f("Peanuts", 30, "g", 170, 7, 5, 14, "PEANUT", true, true, SNACK),
            f("Low Fat Milk", 250, "ml", 120, 9, 12, 4, "DAIRY", true, true, SNACK)
        );
    }

    private static Food f(String name, double size, String unit, double kcal, double protein, double carbs,
                          double fat, String allergens, boolean halal, boolean veg, MealType meal) {
        return new Food(name, size, unit, kcal, protein, carbs, fat, allergens, halal, veg, meal);
    }
}
