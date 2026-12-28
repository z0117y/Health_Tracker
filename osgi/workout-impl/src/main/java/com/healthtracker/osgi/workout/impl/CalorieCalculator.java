package com.healthtracker.osgi.workout.impl;

import com.healthtracker.osgi.workout.api.*;

import java.util.List;

// UC3.5: calories burned = MET x body weight (kg) x hours.
// Plain Java, no Spring, so it can be reused in OSGi.
public class CalorieCalculator {

    // Calories of one exercise, to 1 decimal
    public double calories(ExerciseInfo exercise, double bodyWeightKg, int minutes) {
        return round(exercise.getMet() * bodyWeightKg * minutes / 60);
    }

    // Calories of a whole session: the sum of its exercises, to 1 decimal
    public double total(List<Double> calories) {
        double sum = 0;
        for (double c : calories) {
            sum += c;
        }
        return round(sum);
    }

    static double round(double value) {
        return Math.round(value * 10) / 10.0;
    }
}
