package com.healthtracker.api.model;

import com.healthtracker.wellness.api.Wellness.Goals;
import com.healthtracker.wellness.api.Wellness.Targets;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "wellness_goals")
@NoArgsConstructor
public class WellnessGoals {
    @Id
    private Long userId;
    private int dailySteps;
    private int dailyCalories;
    private double dailySleep;
    private int dailyWater;
    private int weeklySteps;
    private int weeklyCalories;
    private double weeklySleep;
    private int weeklyWater;

    public WellnessGoals(long userId, Goals goals) {
        this.userId = userId;
        dailySteps = goals.daily().steps();
        dailyCalories = goals.daily().calories();
        dailySleep = goals.daily().sleep();
        dailyWater = goals.daily().water();
        weeklySteps = goals.weekly().steps();
        weeklyCalories = goals.weekly().calories();
        weeklySleep = goals.weekly().sleep();
        weeklyWater = goals.weekly().water();
    }

    public Goals toGoals() {
        return new Goals(new Targets(dailySteps, dailyCalories, dailySleep, dailyWater),
                new Targets(weeklySteps, weeklyCalories, weeklySleep, weeklyWater));
    }
}
