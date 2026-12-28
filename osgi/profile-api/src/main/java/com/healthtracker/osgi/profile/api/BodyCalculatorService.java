package com.healthtracker.osgi.profile.api;

// OSGi service: the body formulas (UC1.3). Other modules can use it too, e.g. to get a calorie target from TDEE.
public interface BodyCalculatorService {

    double bmi(double weightKg, double heightCm);

    String bmiCategory(double bmi);

    int bmr(double weightKg, double heightCm, int age, Gender gender);

    int tdee(double weightKg, double heightCm, int age, Gender gender, ActivityLevel level);
}
