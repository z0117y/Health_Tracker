package com.healthtracker.api.profile.logic;

// TDEE = BMR x factor
public enum ActivityLevel {
    SEDENTARY(1.2),      // little or no exercise
    LIGHT(1.375),        // exercise 1-3 days a week
    MODERATE(1.55),      // exercise 3-5 days a week
    ACTIVE(1.725),       // exercise 6-7 days a week
    VERY_ACTIVE(1.9);    // hard exercise every day, or a physical job

    private final double factor;

    ActivityLevel(double factor) {
        this.factor = factor;
    }

    public double factor() {
        return factor;
    }
}
