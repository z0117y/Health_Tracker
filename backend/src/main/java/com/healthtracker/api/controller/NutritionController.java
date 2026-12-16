package com.healthtracker.api.controller;

import com.healthtracker.api.dto.nutrition.*;
import com.healthtracker.api.model.nutrition.DietProfile;
import com.healthtracker.api.model.nutrition.Food;
import com.healthtracker.api.nutrition.logic.Macros;
import com.healthtracker.api.service.NutritionService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

// Module 4 (Nutrition) REST API. Every URL starts with /api/nutrition.
@RestController
@RequestMapping("/api/nutrition")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class NutritionController {

    private final NutritionService nutritionService;

    // UC4.1 + UC4.2: food catalogue. GET is for everyone, POST/PUT/DELETE for ADMIN only.
    @GetMapping("/foods")
    public List<Food> getFoods(@RequestParam(required = false) String search) {
        return nutritionService.getFoods(search);
    }

    @GetMapping("/foods/{id}")
    public Food getFood(@PathVariable Long id) {
        return nutritionService.getFood(id);
    }

    @PostMapping("/foods")
    public Food createFood(@RequestBody Food food) {
        return nutritionService.createFood(food);
    }

    @PutMapping("/foods/{id}")
    public Food updateFood(@PathVariable Long id, @RequestBody Food food) {
        return nutritionService.updateFood(id, food);
    }

    @DeleteMapping("/foods/{id}")
    public ResponseEntity<Void> deleteFood(@PathVariable Long id) {
        nutritionService.deleteFood(id);
        return ResponseEntity.noContent().build();
    }

    // UC4.2: e.g. /foods/3/scale?servings=1.5
    @GetMapping("/foods/{id}/scale")
    public Macros scaleFood(@PathVariable Long id, @RequestParam double servings) {
        return nutritionService.scaleFood(id, servings);
    }

    // UC4.5: is this food safe for me? Empty list = safe.
    @GetMapping("/foods/{id}/check")
    public List<String> checkFood(@PathVariable Long id) {
        return nutritionService.checkFood(id);
    }

    // UC4.3: diet profile
    @GetMapping("/profile")
    public DietProfile getProfile() {
        return nutritionService.getMyProfile();
    }

    @PutMapping("/profile")
    public DietProfile saveProfile(@RequestBody DietProfile profile) {
        return nutritionService.saveMyProfile(profile);
    }

    // UC4.4: log a meal, see a day, delete a meal
    @PostMapping("/meals")
    public MealLogResponse logMeal(@RequestBody MealLogRequest request) {
        return nutritionService.logMeal(request);
    }

    // e.g. /meals?date=2026-12-16 (today if no date)
    @GetMapping("/meals")
    public DaySummary getDay(@RequestParam(required = false)
                             @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return nutritionService.getDay(date);
    }

    @DeleteMapping("/meals/{id}")
    public ResponseEntity<Void> deleteMeal(@PathVariable Long id) {
        nutritionService.deleteMeal(id);
        return ResponseEntity.noContent().build();
    }

    // UC4.6: generate today's meal plan
    @GetMapping("/meal-plan")
    public MealPlanResponse getMealPlan() {
        return nutritionService.generateMealPlan();
    }

    // UC4.7: my compliance summary (last 7 days if no dates)
    @GetMapping("/summary")
    public ComplianceSummary getMySummary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return nutritionService.getMySummary(from, to);
    }

    // UC4.7: a coach views a member's summary
    @GetMapping("/summary/{userId}")
    public ComplianceSummary getMemberSummary(
            @PathVariable Long userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return nutritionService.getMemberSummary(userId, from, to);
    }
}
