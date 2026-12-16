package com.healthtracker.osgi.nutrition.api;

// A member's diet settings and daily targets (UC4.3).
public class DietProfile {
    private long userId;
    private String allergies = "";        // "PEANUT,SHELLFISH"
    private DietType dietType = DietType.NONE;
    private int targetCalories = 2000;
    private int targetProtein = 100;
    private int targetCarbs = 250;
    private int targetFat = 65;

    public DietProfile() {
    }

    public DietProfile(long userId) {
        this.userId = userId;
    }

    public Macros targets() {
        return new Macros(targetCalories, targetProtein, targetCarbs, targetFat);
    }

    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }
    public String getAllergies() { return allergies; }
    public void setAllergies(String allergies) { this.allergies = allergies; }
    public DietType getDietType() { return dietType; }
    public void setDietType(DietType dietType) { this.dietType = dietType; }
    public int getTargetCalories() { return targetCalories; }
    public void setTargetCalories(int targetCalories) { this.targetCalories = targetCalories; }
    public int getTargetProtein() { return targetProtein; }
    public void setTargetProtein(int targetProtein) { this.targetProtein = targetProtein; }
    public int getTargetCarbs() { return targetCarbs; }
    public void setTargetCarbs(int targetCarbs) { this.targetCarbs = targetCarbs; }
    public int getTargetFat() { return targetFat; }
    public void setTargetFat(int targetFat) { this.targetFat = targetFat; }
}
