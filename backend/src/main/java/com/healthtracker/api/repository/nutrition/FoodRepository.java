package com.healthtracker.api.repository.nutrition;

import com.healthtracker.api.model.nutrition.Food;
import com.healthtracker.api.nutrition.logic.MealType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FoodRepository extends JpaRepository<Food, Long> {
    // Search by part of the name, e.g. "rice" finds "White Rice" (UC4.2)
    List<Food> findByNameContainingIgnoreCase(String keyword);

    // Foods for one meal, used by the meal plan (UC4.6)
    List<Food> findByCategory(MealType category);

    boolean existsByNameIgnoreCase(String name);
}
