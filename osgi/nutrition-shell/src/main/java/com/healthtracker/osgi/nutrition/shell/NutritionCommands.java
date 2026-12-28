package com.healthtracker.osgi.nutrition.shell;

import com.healthtracker.osgi.core.api.AuthService;
import com.healthtracker.osgi.core.api.User;
import com.healthtracker.osgi.nutrition.api.*;
import org.osgi.util.tracker.ServiceTracker;

import java.time.LocalDate;
import java.util.List;

// The demo user interface: each public method is one Gogo command, e.g. "nutri:foods rice".
// The current user comes from the shared AuthService: log in first with "ht:login <email> <password>".
public class NutritionCommands {

    static final String[] FUNCTIONS = {
        "usage", "foods", "addfood", "delfood", "scale", "profile", "setprofile",
        "check", "log", "confirm", "day", "delmeal", "plan", "summary"
    };

    private final ServiceTracker<NutritionService, NutritionService> tracker;
    private final ServiceTracker<AuthService, AuthService> authTracker;
    private Object[] pendingMeal;   // a meal waiting for "nutri:confirm" after a warning

    NutritionCommands(ServiceTracker<NutritionService, NutritionService> tracker,
                      ServiceTracker<AuthService, AuthService> authTracker) {
        this.tracker = tracker;
        this.authTracker = authTracker;
    }

    public String usage() {
        return String.join("\n",
            "Module 4 Nutrition commands (log in first with ht:login <email> <password>)",
            "  nutri:foods [search]                              UC4.2 list or search foods",
            "  nutri:scale <foodId> <servings>                   UC4.2 scale servings",
            "  nutri:addfood <name> <size> <unit> <kcal> <protein> <carbs> <fat> <meal> <allergens|-> <halal> <veg>",
            "                                                    UC4.1 add food (ADMIN)",
            "  nutri:delfood <foodId>                            UC4.1 delete food (ADMIN)",
            "  nutri:profile                                     UC4.3 show diet profile",
            "  nutri:setprofile <NONE|HALAL|VEGETARIAN> <allergies|-> <kcal> <protein> <carbs> <fat>",
            "                                                    UC4.3 set diet profile",
            "  nutri:check <foodId>                              UC4.5 allergen and diet check",
            "  nutri:log <foodId> <servings> <meal> [yyyy-mm-dd] UC4.4 log a meal",
            "  nutri:confirm                                     log the last warned meal anyway",
            "  nutri:day [yyyy-mm-dd]                            UC4.4 meals and calorie balance",
            "  nutri:delmeal <mealId>                            delete one of your meals",
            "  nutri:plan                                        UC4.6 generate meal plan",
            "  nutri:summary [memberId] [from to]                UC4.7 macro compliance summary",
            "Meals: BREAKFAST LUNCH DINNER SNACK. Allergens: PEANUT DAIRY EGG GLUTEN SOY FISH SHELLFISH");
    }

    // ---------- UC4.1 / UC4.2 ----------

    public String foods() {
        return foods("");
    }

    public String foods(String search) {
        return run(() -> {
            StringBuilder out = new StringBuilder(String.format("%-4s %-26s %-12s %7s  %-18s %-16s %-9s%n",
                    "ID", "Food", "Serving", "kcal", "P / C / F (g)", "Allergens", "Meal"));
            for (Food f : service().getFoods(search)) {
                out.append(String.format("%-4d %-26s %-12s %7.0f  %-18s %-16s %-9s %s%n",
                        f.getId(), f.getName(), num(f.getServingSize()) + " " + f.getServingUnit(), f.getCalories(),
                        num(f.getProtein()) + " / " + num(f.getCarbs()) + " / " + num(f.getFat()),
                        f.getAllergens().isEmpty() ? "-" : f.getAllergens(), f.getCategory(),
                        (f.isHalal() ? "Halal " : "") + (f.isVegetarian() ? "Veg" : "")));
            }
            return out.toString();
        });
    }

    public String scale(long foodId, double servings) {
        return run(() -> {
            Food food = service().getFood(foodId);
            return num(servings) + " x " + food.getName() + " = " + macros(service().scaleFood(foodId, servings));
        });
    }

    public String addfood(String name, double size, String unit, double kcal, double protein, double carbs,
                          double fat, String meal, String allergens, boolean halal, boolean veg) {
        return run(() -> {
            Food food = new Food(name, size, unit, kcal, protein, carbs, fat, dash(allergens).toUpperCase(),
                    halal, veg, MealType.valueOf(meal.toUpperCase()));
            return "Added food " + service().addFood(me().getRole(), food).getId() + ": " + name;
        });
    }

    public String delfood(long foodId) {
        return run(() -> {
            service().deleteFood(me().getRole(), foodId);
            return "Deleted food " + foodId;
        });
    }

    // ---------- UC4.3 ----------

    public String profile() {
        return run(() -> {
            DietProfile p = service().getProfile(me().getId());
            return "User " + me().getId() + " | diet " + p.getDietType()
                    + " | allergies " + (p.getAllergies().isEmpty() ? "none" : p.getAllergies())
                    + "\nDaily targets: " + macros(p.targets());
        });
    }

    public String setprofile(String dietType, String allergies, int kcal, int protein, int carbs, int fat) {
        return run(() -> {
            DietProfile p = new DietProfile(me().getId());
            p.setDietType(DietType.valueOf(dietType.toUpperCase()));
            p.setAllergies(dash(allergies));
            p.setTargetCalories(kcal);
            p.setTargetProtein(protein);
            p.setTargetCarbs(carbs);
            p.setTargetFat(fat);
            service().saveProfile(me().getId(), p);
            return "Profile saved\n" + profile();
        });
    }

    // ---------- UC4.5 ----------

    public String check(long foodId) {
        return run(() -> {
            List<String> problems = service().checkFood(me().getId(), foodId);
            return problems.isEmpty() ? "Safe: no allergen or diet conflict" : "WARNING\n  " + String.join("\n  ", problems);
        });
    }

    // ---------- UC4.4 ----------

    public String log(long foodId, double servings, String meal) {
        return log(foodId, servings, meal, LocalDate.now().toString());
    }

    public String log(long foodId, double servings, String meal, String date) {
        return run(() -> saveMeal(foodId, servings, MealType.valueOf(meal.toUpperCase()), LocalDate.parse(date), false));
    }

    public String confirm() {
        if (pendingMeal == null || !pendingMeal[4].equals(run(() -> String.valueOf(me().getId())))) {
            return "Nothing to confirm";
        }
        Object[] m = pendingMeal;
        return run(() -> saveMeal((Long) m[0], (Double) m[1], (MealType) m[2], (LocalDate) m[3], true));
    }

    private String saveMeal(long foodId, double servings, MealType meal, LocalDate date, boolean confirmed) {
        MealLogResult result = service().logMeal(me().getId(), foodId, servings, meal, date, confirmed);
        if (!result.logged()) {
            pendingMeal = new Object[]{foodId, servings, meal, date, String.valueOf(me().getId())};
            return "WARNING\n  " + String.join("\n  ", result.warnings())
                    + "\nNot logged. Type 'nutri:confirm' to log it anyway.";
        }
        pendingMeal = null;
        MealLog m = result.meal();
        return "Logged meal " + m.id() + ": " + num(m.servings()) + " x " + m.foodName() + " (" + m.mealType()
                + ", " + m.logDate() + ") = " + macros(m.macros());
    }

    public String day() {
        return day(LocalDate.now().toString());
    }

    public String day(String date) {
        return run(() -> {
            DaySummary d = service().getDay(me().getId(), LocalDate.parse(date));
            StringBuilder out = new StringBuilder("Meals on " + d.date() + "\n");
            for (MealLog m : d.meals()) {
                out.append(String.format("  [%d] %-9s %s x %s = %s%n", m.id(), m.mealType(), num(m.servings()),
                        m.foodName(), macros(m.macros())));
            }
            if (d.meals().isEmpty()) {
                out.append("  (none)\n");
            }
            out.append("Eaten:  ").append(macros(d.eaten())).append('\n');
            out.append("Target: ").append(macros(d.target())).append('\n');
            out.append(d.caloriesRemaining() >= 0 ? "Calories left: " + num(d.caloriesRemaining())
                    : "Over target by: " + num(-d.caloriesRemaining())).append(" kcal");
            for (MacroGap g : d.status()) {
                if (g.nutrient().equals("Calories") && "ON_TRACK".equals(g.status()) && d.caloriesRemaining() != 0) {
                    out.append(", within the 10% limit");
                }
            }
            out.append('\n');
            out.append("Status:");
            for (MacroGap g : d.status()) {
                out.append("  ").append(g.nutrient()).append(' ').append(label(g.status()));
            }
            return out.toString();
        });
    }

    public String delmeal(long mealId) {
        return run(() -> {
            service().deleteMeal(me().getId(), mealId);
            return "Deleted meal " + mealId;
        });
    }

    // ---------- UC4.6 ----------

    public String plan() {
        return run(() -> {
            MealPlan plan = service().generateMealPlan(me().getId());
            StringBuilder out = new StringBuilder("Meal plan for " + plan.targetCalories() + " kcal and "
                    + plan.targetProtein() + " g protein (25% / 35% / 30% / 10%)\n");
            if (plan.meals().isEmpty()) {
                return out.append("No safe foods found for your profile.").toString();   // same text as the web page
            }
            for (PlannedMeal m : plan.meals()) {
                StringBuilder foods = new StringBuilder();
                for (PlannedItem i : m.items()) {
                    foods.append(foods.length() == 0 ? "" : " + ").append(i.foodName()).append(" x ").append(num(i.servings()));
                }
                out.append(String.format("  %-9s budget %4.0f kcal %4s g P | %s = %s%n", m.mealType(), m.calorieBudget(),
                        num(m.proteinBudget()), foods, macros(m.macros())));
            }
            out.append("Total: ").append(macros(plan.total()));
            return out.toString();
        });
    }

    // ---------- UC4.7 ----------

    public String summary() {
        return run(() -> summary(me().getId()));
    }

    public String summary(long memberId) {
        return summary(memberId, LocalDate.now().minusDays(6).toString(), LocalDate.now().toString());
    }

    public String summary(String from, String to) {
        return run(() -> summary(me().getId(), from, to));
    }

    public String summary(long memberId, String from, String to) {
        return run(() -> {
            auth().requireAccessTo(memberId);   // self, the assigned coach, or an admin
            ComplianceSummary s = service().getSummary(me().getRole(), me().getId(), memberId, LocalDate.parse(from), LocalDate.parse(to));
            StringBuilder out = new StringBuilder("Member " + s.userId() + ", average per day over " + s.days()
                    + (s.days() == 1 ? " day (" : " days (") + s.from() + " to " + s.to() + ")\n");
            out.append(String.format("  %-9s %8s %8s %6s  %-9s %s%n", "Nutrient", "Target", "Average", "%", "Status", "Gap"));
            for (MacroGap g : s.gaps()) {
                out.append(String.format("  %-9s %8s %8s %5d%%  %-9s %s%n", g.nutrient(), num(g.target()),
                        num(g.actual()), g.percent(), label(g.status()), gapText(g)));
            }
            return out.toString();
        });
    }

    // ---------- helpers ----------

    // Same text as the web Summary page, e.g. "167.5 over, within the 10% limit"
    private String gapText(MacroGap g) {
        String text = g.gap() > 0 ? num(g.gap()) + " to go" : g.gap() < 0 ? num(-g.gap()) + " over" : "On target";
        return g.gap() != 0 && "ON_TRACK".equals(g.status()) ? text + ", within the 10% limit" : text;
    }

    // The logged-in user from the shared core login. Throws "Please log in first" if nobody is.
    private User me() {
        return auth().requireLogin();
    }

    private AuthService auth() {
        AuthService auth = authTracker.getService();
        if (auth == null) {
            throw new IllegalStateException("AuthService is not available. Is core-impl started?");
        }
        return auth;
    }

    private NutritionService service() {
        NutritionService service = tracker.getService();
        if (service == null) {
            throw new IllegalStateException("NutritionService is not available. Is the nutrition-impl bundle started?");
        }
        return service;
    }

    private interface Action {
        String call();
    }

    // Shows a short error instead of a long stack trace
    private String run(Action action) {
        try {
            return action.call();
        } catch (RuntimeException e) {
            return "Error: " + e.getMessage();
        }
    }

    // Same words as the Angular pages
    private static String label(String status) {
        return switch (status) {
            case "ON_TRACK" -> "On track";
            case "OVER" -> "Over";
            default -> "Under";
        };
    }

    private static String macros(Macros m) {
        return num(m.calories()) + " kcal, P " + num(m.protein()) + "g, C " + num(m.carbs()) + "g, F " + num(m.fat()) + "g";
    }

    private static String num(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    private static String dash(String text) {
        return "-".equals(text) ? "" : text;
    }
}
