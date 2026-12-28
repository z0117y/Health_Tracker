package com.healthtracker.osgi.health.api;

import java.time.LocalDateTime;

// One saved set of daily numbers. Same fields as the Spring Boot HealthRecord entity.
// To add a metric, add a field with a getter and setter here.
public class HealthRecord {
    private long id;
    private long userId;
    private LocalDateTime date;
    private int steps;
    private int calories;
    private int heartRate;   // BPM
    private double sleep;    // hours
    private int water;       // ml

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }
    public LocalDateTime getDate() { return date; }
    public void setDate(LocalDateTime date) { this.date = date; }
    public int getSteps() { return steps; }
    public void setSteps(int steps) { this.steps = steps; }
    public int getCalories() { return calories; }
    public void setCalories(int calories) { this.calories = calories; }
    public int getHeartRate() { return heartRate; }
    public void setHeartRate(int heartRate) { this.heartRate = heartRate; }
    public double getSleep() { return sleep; }
    public void setSleep(double sleep) { this.sleep = sleep; }
    public int getWater() { return water; }
    public void setWater(int water) { this.water = water; }
}
