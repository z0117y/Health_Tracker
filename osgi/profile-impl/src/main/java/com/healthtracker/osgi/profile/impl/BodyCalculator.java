package com.healthtracker.osgi.profile.impl;

import com.healthtracker.osgi.profile.api.ActivityLevel;
import com.healthtracker.osgi.profile.api.BodyCalculatorService;
import com.healthtracker.osgi.profile.api.Gender;

// The body formulas of UC1.3 (copied from the Spring Boot profile/logic package)
public class BodyCalculator implements BodyCalculatorService {

    // Body Mass Index: weight (kg) / height (m) squared, to 1 decimal
    @Override
    public double bmi(double weightKg, double heightCm) {
        double heightM = heightCm / 100;
        return Math.round(weightKg / (heightM * heightM) * 10) / 10.0;
    }

    // World Health Organization groups for adults
    @Override
    public String bmiCategory(double bmi) {
        if (bmi < 18.5) return "UNDERWEIGHT";
        if (bmi < 25) return "NORMAL";
        if (bmi < 30) return "OVERWEIGHT";
        return "OBESE";
    }

    // Basal Metabolic Rate: calories the body burns at rest in a day (Mifflin-St Jeor formula)
    @Override
    public int bmr(double weightKg, double heightCm, int age, Gender gender) {
        return (int) Math.round(exactBmr(weightKg, heightCm, age, gender));
    }

    // Total Daily Energy Expenditure: BMR plus the calories burned by activity
    @Override
    public int tdee(double weightKg, double heightCm, int age, Gender gender, ActivityLevel level) {
        return (int) Math.round(exactBmr(weightKg, heightCm, age, gender) * level.factor());
    }

    private double exactBmr(double weightKg, double heightCm, int age, Gender gender) {
        return 10 * weightKg + 6.25 * heightCm - 5 * age + (gender == Gender.MALE ? 5 : -161);
    }
}
