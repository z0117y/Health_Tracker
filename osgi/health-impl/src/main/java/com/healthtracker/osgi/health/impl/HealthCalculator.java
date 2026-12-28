package com.healthtracker.osgi.health.impl;

import com.healthtracker.osgi.health.api.DashboardSummary;
import com.healthtracker.osgi.health.api.Goal;
import com.healthtracker.osgi.health.api.HealthCalculatorService;
import com.healthtracker.osgi.health.api.HealthRecord;
import com.healthtracker.osgi.health.api.MetricSummary;

import java.util.List;
import java.util.function.ToDoubleFunction;

// The formulas of the Angular dashboard and history pages, in plain Java
public class HealthCalculator implements HealthCalculatorService {

    static final int STEPS_TARGET = 10000;
    static final int CALORIES_TARGET = 2500;   // kcal
    static final int WATER_TARGET = 2500;      // ml
    static final int SLEEP_TARGET = 8;         // hours

    // ---------- Dashboard ----------

    @Override
    public DashboardSummary dashboard(HealthRecord r) {
        double steps = (double) r.getSteps() / STEPS_TARGET;
        double calories = (double) r.getCalories() / CALORIES_TARGET;
        double water = (double) r.getWater() / WATER_TARGET;
        double sleep = r.getSleep() / SLEEP_TARGET;

        int progress = (int) Math.round((steps + calories + water + sleep) / 4 * 100);
        int score = (int) Math.min(10, Math.round((steps * 0.3 + calories * 0.2 + water * 0.2 + sleep * 0.3) * 10));

        List<Goal> goals = List.of(
                goal("10K Steps", r.getSteps(), STEPS_TARGET, "steps"),
                goal("Calorie Target", r.getCalories(), CALORIES_TARGET, "kcal"),
                goal("Good Sleep", r.getSleep(), SLEEP_TARGET, "hours"),
                goal("Hydration Goal", r.getWater(), WATER_TARGET, "ml"));
        List<String> insights = List.of(stepsInsight(r.getSteps()), caloriesInsight(r.getCalories()),
                sleepInsight(r.getSleep()), waterInsight(r.getWater()));

        return new DashboardSummary(progress, activityLevel(steps + calories), hydration(water * 100), score,
                heartRateZone(r.getHeartRate()), sleepQuality(r.getSleep()), goals, insights);
    }

    private Goal goal(String title, double value, int target, String unit) {
        return new Goal(title, value, target, unit, value / target * 100, value >= target);
    }

    private String activityLevel(double score) {
        if (score >= 1.8) return "High";
        if (score >= 1.2) return "Moderate";
        return "Low";
    }

    private String hydration(double percent) {
        if (percent >= 90) return "Optimal";
        if (percent >= 70) return "Good";
        if (percent >= 50) return "Fair";
        return "Low";
    }

    private String heartRateZone(int bpm) {
        if (bpm < 60) return "Low";
        if (bpm <= 100) return "Normal";
        return "High";
    }

    private String sleepQuality(double hours) {
        if (hours >= 7 && hours <= 9) return "Optimal Sleep";
        if (hours >= 6) return "Adequate Sleep";
        return "Insufficient Sleep";
    }

    // ---------- Daily insights ----------

    private String stepsInsight(int steps) {
        double percent = steps * 100.0 / STEPS_TARGET;
        if (steps == 0) return "Start walking to reach your daily goal of 10,000 steps";
        if (percent >= 100) return "Great job! You've reached your daily goal of 10,000 steps";
        if (percent >= 75) return "Almost there! Only " + (STEPS_TARGET - steps) + " steps to reach your goal";
        if (percent >= 50) return "You're halfway there! Keep moving to reach your goal";
        if (percent >= 25) return "Good start! Try to take more frequent walks";
        return "Try to increase your daily steps for better health";
    }

    private String caloriesInsight(int calories) {
        double percent = calories * 100.0 / CALORIES_TARGET;
        if (calories == 0) return "Start tracking your calorie burn to reach 2,500 kcal goal";
        if (percent >= 100) return "Excellent! You've met your daily calorie burn target";
        if (percent >= 75) return "Good progress! " + (CALORIES_TARGET - calories) + " more calories to reach your goal";
        if (percent >= 50) return "Keep up the activity to increase calorie burn";
        if (percent >= 25) return "Consider increasing your physical activity";
        return "Try to be more active to increase calorie burn";
    }

    private String sleepInsight(double sleep) {
        if (sleep == 0) return "Don't forget to log your sleep duration";
        if (sleep > 9) return "You're sleeping more than recommended. Aim for 7-9 hours";
        if (sleep >= 7) return "Perfect! You're getting optimal sleep";
        if (sleep >= 6) return "Try to get a bit more sleep for optimal rest";
        return "You're not getting enough sleep. Aim for 7-9 hours";
    }

    private String waterInsight(int water) {
        double percent = water * 100.0 / WATER_TARGET;
        if (water == 0) return "Start tracking your water intake to reach 2,500ml goal";
        if (percent >= 100) return "Excellent! You're well hydrated";
        if (percent >= 75) return "Almost there! " + (WATER_TARGET - water) + "ml more to reach your goal";
        if (percent >= 50) return "Keep drinking water throughout the day";
        if (percent >= 25) return "Try to increase your water intake";
        return "Remember to stay hydrated throughout the day";
    }

    // ---------- History ----------

    @Override
    public List<MetricSummary> history(List<HealthRecord> records) {
        return List.of(
                metric("Steps", "steps", records, HealthRecord::getSteps),
                metric("Calories", "kcal", records, HealthRecord::getCalories),
                metric("Heart Rate", "BPM", records, HealthRecord::getHeartRate),
                metric("Sleep", "hours", records, HealthRecord::getSleep),
                metric("Water", "ml", records, HealthRecord::getWater));
    }

    private MetricSummary metric(String name, String unit, List<HealthRecord> records,
                                 ToDoubleFunction<HealthRecord> value) {
        return new MetricSummary(name, unit, Math.round(average(records, value)), trend(records, value));
    }

    // The web page takes its "newest 7" from the wrong end of the list, so its sign is reversed.
    // Here the newest 7 records are compared with the 7 before them.
    private Long trend(List<HealthRecord> records, ToDoubleFunction<HealthRecord> value) {
        if (records.size() <= 7) {
            return null;
        }
        double recent = average(records.subList(0, 7), value);
        double previous = average(records.subList(7, Math.min(14, records.size())), value);
        return previous == 0 ? null : Math.round((recent - previous) / previous * 100);
    }

    private double average(List<HealthRecord> records, ToDoubleFunction<HealthRecord> value) {
        return records.stream().mapToDouble(value).average().orElse(0);
    }
}
