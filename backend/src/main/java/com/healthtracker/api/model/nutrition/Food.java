package com.healthtracker.api.model.nutrition;

import com.healthtracker.api.nutrition.logic.*;
import jakarta.persistence.*;
import lombok.Data;

// One item in the food catalogue (UC4.1). Nutrition values are for ONE serving.
@Data
@Entity
@Table(name = "foods")
public class Food implements FoodInfo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String name;

    private double servingSize;   // e.g. 100
    private String servingUnit;   // e.g. "g", "ml", "piece"

    private double calories;      // kcal per serving
    private double protein;       // grams per serving
    private double carbs;         // grams per serving
    private double fat;           // grams per serving

    // Comma separated, e.g. "PEANUT,DAIRY". Empty when the food has no allergens.
    private String allergens = "";

    private boolean halal;
    private boolean vegetarian;

    // Which meal this food suits best, used by the meal plan (UC4.6).
    @Enumerated(EnumType.STRING)
    private MealType category;
}
