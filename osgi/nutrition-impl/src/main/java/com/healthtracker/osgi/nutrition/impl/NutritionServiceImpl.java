package com.healthtracker.osgi.nutrition.impl;

import com.healthtracker.osgi.nutrition.api.*;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

// OSGi version of the Spring Boot NutritionService.
// Same use cases and same rules. The difference: data is kept in memory (maps) instead of
// PostgreSQL, and the calculator and allergen checker come in as OSGi services.
public class NutritionServiceImpl implements NutritionService {

    private final NutritionCalculatorService calculator;
    private final AllergenCheckerService allergenChecker;
    private final MealPlanSelector mealPlanSelector;

    // In-memory "tables"
    private final Map<Long, Food> foods = new ConcurrentHashMap<>();
    private final Map<Long, DietProfile> profiles = new ConcurrentHashMap<>();
    private final Map<Long, MealLog> meals = new ConcurrentHashMap<>();
    private final AtomicLong nextFoodId = new AtomicLong(1);
    private final AtomicLong nextMealId = new AtomicLong(1);

    public NutritionServiceImpl(NutritionCalculatorService calculator, AllergenCheckerService allergenChecker) {
        this.calculator = calculator;
        this.allergenChecker = allergenChecker;
        this.mealPlanSelector = new MealPlanSelector(allergenChecker, calculator);
        for (Food food : SeedFoods.all()) {
            saveNewFood(food);
        }
    }

    // ---------- UC4.1 Manage Food Catalogue (Admin) ----------

    @Override
    public List<Food> getFoods(String search) {
        List<Food> result = new ArrayList<>();
        for (Food food : foods.values()) {
            if (search == null || search.isBlank()
                    || food.getName().toLowerCase().contains(search.trim().toLowerCase())) {
                result.add(food);
            }
        }
        result.sort(Comparator.comparing(Food::getId));
        return result;
    }

    @Override
    public Food getFood(long id) {
        Food food = foods.get(id);
        if (food == null) {
            throw new IllegalArgumentException("Food " + id + " not found");
        }
        return food;
    }

    @Override
    public Food addFood(String role, Food food) {
        requireAdmin(role);
        validateFood(food);
        for (Food existing : foods.values()) {
            if (existing.getName().equalsIgnoreCase(food.getName())) {
                throw new IllegalArgumentException("A food with this name already exists");
            }
        }
        return saveNewFood(food);
    }

    @Override
    public Food updateFood(String role, long id, Food changes) {
        requireAdmin(role);
        validateFood(changes);
        getFood(id);
        changes.setId(id);
        foods.put(id, changes);
        return changes;
    }

    @Override
    public void deleteFood(String role, long id) {
        requireAdmin(role);
        getFood(id);
        for (MealLog meal : meals.values()) {
            if (meal.foodId() == id) {
                throw new IllegalStateException("This food is already in members' meal logs, so it cannot be deleted");
            }
        }
        foods.remove(id);
    }

    private Food saveNewFood(Food food) {
        food.setId(nextFoodId.getAndIncrement());
        foods.put(food.getId(), food);
        return food;
    }

    private void validateFood(Food food) {
        if (food.getName() == null || food.getName().isBlank()) {
            throw new IllegalArgumentException("Name is required");
        }
        if (food.getCalories() < 0 || food.getProtein() < 0 || food.getCarbs() < 0 || food.getFat() < 0) {
            throw new IllegalArgumentException("Nutrition values cannot be negative");
        }
        if (food.getCategory() == null) {
            throw new IllegalArgumentException("Category is required");
        }
    }

    // ---------- UC4.2 Search Food and Scale Servings ----------

    @Override
    public Macros scaleFood(long foodId, double servings) {
        return calculator.scale(getFood(foodId), servings);
    }

    // ---------- UC4.3 Set Diet Profile ----------

    @Override
    public DietProfile getProfile(long userId) {
        return profiles.getOrDefault(userId, new DietProfile(userId));
    }

    @Override
    public DietProfile saveProfile(long userId, DietProfile profile) {
        if (profile.getTargetCalories() <= 0 || profile.getTargetProtein() < 0
                || profile.getTargetCarbs() < 0 || profile.getTargetFat() < 0) {
            throw new IllegalArgumentException("Targets must be positive numbers");
        }
        profile.setUserId(userId);
        profile.setAllergies(profile.getAllergies() == null ? "" : profile.getAllergies().toUpperCase());
        if (profile.getDietType() == null) {
            profile.setDietType(DietType.NONE);
        }
        profiles.put(userId, profile);
        return profile;
    }

    // ---------- UC4.5 Check Allergen and Diet Conflict ----------

    @Override
    public List<String> checkFood(long userId, long foodId) {
        DietProfile profile = getProfile(userId);
        return allergenChecker.check(getFood(foodId), profile.getAllergies(), profile.getDietType());
    }

    // ---------- UC4.4 Log Meal and View Calorie Balance ----------

    @Override
    public MealLogResult logMeal(long userId, long foodId, double servings, MealType mealType,
                                 LocalDate date, boolean confirmed) {
        if (mealType == null) {
            throw new IllegalArgumentException("Meal type is required");
        }
        Food food = getFood(foodId);
        Macros macros = calculator.scale(food, servings);

        // UC4.4 includes UC4.5: warn first, only save after the member confirms
        List<String> warnings = checkFood(userId, foodId);
        if (!warnings.isEmpty() && !confirmed) {
            return new MealLogResult(false, warnings, null);
        }

        MealLog meal = new MealLog(nextMealId.getAndIncrement(), userId, foodId, food.getName(), mealType,
                servings, date == null ? LocalDate.now() : date, macros);
        meals.put(meal.id(), meal);
        return new MealLogResult(true, warnings, meal);
    }

    @Override
    public DaySummary getDay(long userId, LocalDate date) {
        LocalDate day = date == null ? LocalDate.now() : date;
        List<MealLog> list = mealsOf(userId, day, day);
        Macros eaten = calculator.total(list.stream().map(MealLog::macros).toList());
        Macros target = getProfile(userId).targets();
        return new DaySummary(day, list, eaten, target, Macros.round(target.calories() - eaten.calories()),
                calculator.compare(eaten, target));
    }

    @Override
    public void deleteMeal(long userId, long mealId) {
        MealLog meal = meals.get(mealId);
        if (meal == null) {
            throw new IllegalArgumentException("Meal " + mealId + " not found");
        }
        if (meal.userId() != userId) {
            throw new SecurityException("You can only delete your own meals");
        }
        meals.remove(mealId);
    }

    // ---------- UC4.6 Generate Rule-Based Meal Plan ----------

    @Override
    public MealPlan generateMealPlan(long userId) {
        DietProfile profile = getProfile(userId);
        List<PlannedMeal> plan = mealPlanSelector.plan(profile.getTargetCalories(), profile.getTargetProtein(),
                profile.getAllergies(), profile.getDietType(), getFoods(null));
        Macros total = calculator.total(plan.stream().map(PlannedMeal::macros).toList());
        return new MealPlan(profile.getTargetCalories(), profile.getTargetProtein(), plan, total);
    }

    // ---------- UC4.7 View Macro Compliance and Gap Summary ----------

    @Override
    public ComplianceSummary getSummary(String callerRole, long callerId, long memberId,
                                        LocalDate from, LocalDate to) {
        // A member sees only their own summary. For a coach, nutrition-shell has already checked
        // with AuthService.requireAccessTo that the member is assigned to them (Module 1).
        boolean coach = "COACH".equals(callerRole) || "ADMIN".equals(callerRole);
        if (memberId != callerId && !coach) {
            throw new SecurityException("Only a coach can view another member's summary");
        }
        LocalDate end = to == null ? LocalDate.now() : to;
        LocalDate start = from == null ? end.minusDays(6) : from;
        if (start.isAfter(end)) {
            throw new IllegalArgumentException("'from' must be before 'to'");
        }
        int days = (int) ChronoUnit.DAYS.between(start, end) + 1;

        Macros total = calculator.total(mealsOf(memberId, start, end).stream().map(MealLog::macros).toList());
        Macros average = total.times(1.0 / days);
        Macros target = getProfile(memberId).targets();
        return new ComplianceSummary(memberId, start, end, days, average, target,
                calculator.compare(average, target));
    }

    // ---------- helpers ----------

    private List<MealLog> mealsOf(long userId, LocalDate from, LocalDate to) {
        List<MealLog> list = new ArrayList<>();
        for (MealLog meal : meals.values()) {
            if (meal.userId() == userId && !meal.logDate().isBefore(from) && !meal.logDate().isAfter(to)) {
                list.add(meal);
            }
        }
        list.sort(Comparator.comparing(MealLog::id));
        return list;
    }

    private void requireAdmin(String role) {
        if (!"ADMIN".equals(role)) {
            throw new SecurityException("Only ADMIN can change the food catalogue");
        }
    }
}
