package com.healthtracker.osgi.health.api;

import java.util.List;

// What the dashboard page shows for one record
public record DashboardSummary(int goalProgressPct, String activityLevel, String hydrationStatus, int healthScore,
                               String heartRateZone, String sleepQuality, List<Goal> goals, List<String> insights) {
}
