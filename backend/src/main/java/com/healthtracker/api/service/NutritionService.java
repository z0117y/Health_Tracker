package com.healthtracker.api.service;

import com.healthtracker.api.dto.nutrition.*;
import com.healthtracker.api.model.User;
import com.healthtracker.api.model.nutrition.DietProfile;
import com.healthtracker.api.model.nutrition.Food;
import com.healthtracker.api.model.nutrition.MealLog;
import com.healthtracker.api.nutrition.logic.*;
import com.healthtracker.api.repository.UserRepository;
import com.healthtracker.api.repository.nutrition.DietProfileRepository;
import com.healthtracker.api.repository.nutrition.FoodRepository;
import com.healthtracker.api.repository.nutrition.MealLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

// Module 4 (Nutrition). This class only loads and saves data.
// The real rules live in the plain Java classes in nutrition/logic,
// so the OSGi version can reuse them.
@Service
@RequiredArgsConstructor
public class NutritionService {

    private final FoodRepository foodRepository;
    private final DietProfileRepository dietProfileRepository;
    private final MealLogRepository mealLogRepository;
    private final UserRepository userRepository;

    private final NutritionCalculator calculator = new NutritionCalculator();
    private final AllergenChecker allergenChecker = new AllergenChecker();
    private final MealPlanSelector mealPlanSelector = new MealPlanSelector(allergenChecker, calculator);

    // ---------- UC4.1 Manage Food Catalogue (Admin) ----------

    public List<Food> getFoods(String search) {
        if (search == null || search.isBlank()) {
            return foodRepository.findAll();
        }
        return foodRepository.findByNameContainingIgnoreCase(search.trim());
    }

    public Food getFood(Long id) {
        return foodRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Food not found"));
    }

    public Food createFood(Food food) {
        requireRole("ADMIN");
        validateFood(food);
        if (foodRepository.existsByNameIgnoreCase(food.getName())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A food with this name already exists");
        }
        food.setId(null);
        return foodRepository.save(food);
    }

    public Food updateFood(Long id, Food changes) {
        requireRole("ADMIN");
        validateFood(changes);
        Food food = getFood(id);
        food.setName(changes.getName());
        food.setServingSize(changes.getServingSize());
        food.setServingUnit(changes.getServingUnit());
        food.setCalories(changes.getCalories());
        food.setProtein(changes.getProtein());
        food.setCarbs(changes.getCarbs());
        food.setFat(changes.getFat());
        food.setAllergens(changes.getAllergens());
        food.setHalal(changes.isHalal());
        food.setVegetarian(changes.isVegetarian());
        food.setCategory(changes.getCategory());
        return foodRepository.save(food);
    }

    public void deleteFood(Long id) {
        requireRole("ADMIN");
        Food food = getFood(id);
        if (mealLogRepository.existsByFoodId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This food is already in members' meal logs, so it cannot be deleted");
        }
        foodRepository.delete(food);
    }

    private void validateFood(Food food) {
        if (food.getName() == null || food.getName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name is required");
        }
        if (food.getCalories() < 0 || food.getProtein() < 0 || food.getCarbs() < 0 || food.getFat() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nutrition values cannot be negative");
        }
        if (food.getCategory() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category is required");
        }
    }

    // ---------- UC4.2 Search Food and Scale Servings ----------

    public Macros scaleFood(Long foodId, double servings) {
        try {
            return calculator.scale(getFood(foodId), servings);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    // ---------- UC4.3 Set Diet Profile ----------

    // Returns the saved profile, or a default one (not saved yet) for a new member
    public DietProfile getMyProfile() {
        User me = currentUser();
        return dietProfileRepository.findByUserId(me.getId()).orElseGet(() -> {
            DietProfile profile = new DietProfile();
            profile.setUser(me);
            return profile;
        });
    }

    public DietProfile saveMyProfile(DietProfile changes) {
        if (changes.getTargetCalories() <= 0 || changes.getTargetProtein() < 0
                || changes.getTargetCarbs() < 0 || changes.getTargetFat() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Targets must be positive numbers");
        }
        DietProfile profile = getMyProfile();
        profile.setAllergies(changes.getAllergies() == null ? "" : changes.getAllergies().toUpperCase());
        profile.setDietType(changes.getDietType() == null ? DietType.NONE : changes.getDietType());
        profile.setTargetCalories(changes.getTargetCalories());
        profile.setTargetProtein(changes.getTargetProtein());
        profile.setTargetCarbs(changes.getTargetCarbs());
        profile.setTargetFat(changes.getTargetFat());
        return dietProfileRepository.save(profile);
    }

    // ---------- UC4.5 Check Allergen and Diet Conflict ----------

    public List<String> checkFood(Long foodId) {
        DietProfile profile = getMyProfile();
        return allergenChecker.check(getFood(foodId), profile.getAllergies(), profile.getDietType());
    }

    // ---------- UC4.4 Log Meal and View Calorie Balance ----------

    public MealLogResponse logMeal(MealLogRequest request) {
        if (request.foodId() == null || request.mealType() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "foodId and mealType are required");
        }
        Food food = getFood(request.foodId());
        Macros macros = scaleFood(food.getId(), request.servings());

        // UC4.4 includes UC4.5: warn first, only save after the member confirms
        List<String> warnings = checkFood(food.getId());
        if (!warnings.isEmpty() && !request.confirmed()) {
            return new MealLogResponse(false, warnings, null);
        }

        MealLog log = new MealLog();
        log.setUser(currentUser());
        log.setFood(food);
        log.setMealType(request.mealType());
        log.setServings(request.servings());
        log.setLogDate(request.date() == null ? LocalDate.now() : request.date());
        log.setCalories(macros.calories());
        log.setProtein(macros.protein());
        log.setCarbs(macros.carbs());
        log.setFat(macros.fat());
        return new MealLogResponse(true, warnings, mealLogRepository.save(log));
    }

    public DaySummary getDay(LocalDate date) {
        LocalDate day = date == null ? LocalDate.now() : date;
        DietProfile profile = getMyProfile();
        List<MealLog> meals = mealLogRepository.findByUserIdAndLogDate(currentUser().getId(), day);

        Macros eaten = calculator.total(meals.stream().map(this::macrosOf).toList());
        Macros target = targetsOf(profile);
        double remaining = Math.round((target.calories() - eaten.calories()) * 10) / 10.0;
        // Same UNDER / ON_TRACK / OVER rule as the summary page (UC4.7), so both pages agree
        return new DaySummary(day, meals, eaten, target, remaining, calculator.compare(eaten, target));
    }

    public void deleteMeal(Long mealId) {
        MealLog log = mealLogRepository.findById(mealId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Meal not found"));
        if (!log.getUser().getId().equals(currentUser().getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only delete your own meals");
        }
        mealLogRepository.delete(log);
    }

    // ---------- UC4.6 Generate Rule-Based Meal Plan ----------

    public MealPlanResponse generateMealPlan() {
        DietProfile profile = getMyProfile();
        List<PlannedMeal> meals = mealPlanSelector.plan(profile.getTargetCalories(), profile.getTargetProtein(),
                profile.getAllergies(), profile.getDietType(), foodRepository.findAll());
        Macros total = calculator.total(meals.stream().map(PlannedMeal::macros).toList());
        return new MealPlanResponse(profile.getTargetCalories(), profile.getTargetProtein(), meals, total);
    }

    // ---------- UC4.7 View Macro Compliance and Gap Summary ----------

    // Member: own summary
    public ComplianceSummary getMySummary(LocalDate from, LocalDate to) {
        return buildSummary(currentUser().getId(), from, to);
    }

    // Coach: a summary of a member assigned to them (Module 1). Admin: any member.
    public ComplianceSummary getMemberSummary(Long userId, LocalDate from, LocalDate to) {
        User me = currentUser();
        if (!"COACH".equals(me.getRole()) && !"ADMIN".equals(me.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only a coach can view a member's summary");
        }
        User member = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Member not found"));
        if ("COACH".equals(me.getRole()) && !member.isCoachedBy(me)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This member is not assigned to you");
        }
        return buildSummary(userId, from, to);
    }

    private ComplianceSummary buildSummary(Long userId, LocalDate from, LocalDate to) {
        LocalDate end = to == null ? LocalDate.now() : to;
        LocalDate start = from == null ? end.minusDays(6) : from;   // default: last 7 days
        if (start.isAfter(end)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "'from' must be before 'to'");
        }
        int days = (int) ChronoUnit.DAYS.between(start, end) + 1;

        List<MealLog> meals = mealLogRepository.findByUserIdAndLogDateBetween(userId, start, end);
        Macros total = calculator.total(meals.stream().map(this::macrosOf).toList());
        Macros average = total.times(1.0 / days);

        DietProfile profile = dietProfileRepository.findByUserId(userId).orElseGet(DietProfile::new);
        Macros target = targetsOf(profile);
        return new ComplianceSummary(userId, start, end, days, average, target,
                calculator.compare(average, target));
    }

    // ---------- helpers ----------

    private Macros macrosOf(MealLog log) {
        return new Macros(log.getCalories(), log.getProtein(), log.getCarbs(), log.getFat());
    }

    private Macros targetsOf(DietProfile p) {
        return new Macros(p.getTargetCalories(), p.getTargetProtein(), p.getTargetCarbs(), p.getTargetFat());
    }

    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in"));
    }

    private void requireRole(String role) {
        if (!role.equals(currentUser().getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only " + role + " can do this");
        }
    }
}
