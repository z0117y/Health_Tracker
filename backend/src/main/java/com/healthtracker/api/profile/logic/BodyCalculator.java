package com.healthtracker.api.profile.logic;

// The body formulas of UC1.3. Plain Java with no Spring code, so the OSGi version uses the same rules.
public class BodyCalculator {

    // Body Mass Index: weight (kg) / height (m) squared, to 1 decimal
    public double bmi(double weightKg, double heightCm) {
        double heightM = heightCm / 100;
        return Math.round(weightKg / (heightM * heightM) * 10) / 10.0;
    }

    // World Health Organization groups for adults
    public String bmiCategory(double bmi) {
        if (bmi < 18.5) return "UNDERWEIGHT";
        if (bmi < 25) return "NORMAL";
        if (bmi < 30) return "OVERWEIGHT";
        return "OBESE";
    }

    // Basal Metabolic Rate: calories the body burns at rest in a day (Mifflin-St Jeor formula)
    public int bmr(double weightKg, double heightCm, int age, Gender gender) {
        return (int) Math.round(exactBmr(weightKg, heightCm, age, gender));
    }

    // Total Daily Energy Expenditure: BMR plus the calories burned by activity
    public int tdee(double weightKg, double heightCm, int age, Gender gender, ActivityLevel level) {
        return (int) Math.round(exactBmr(weightKg, heightCm, age, gender) * level.factor());
    }

    private double exactBmr(double weightKg, double heightCm, int age, Gender gender) {
        return 10 * weightKg + 6.25 * heightCm - 5 * age + (gender == Gender.MALE ? 5 : -161);
    }
}
