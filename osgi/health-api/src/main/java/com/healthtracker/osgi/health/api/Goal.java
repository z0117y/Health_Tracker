package com.healthtracker.osgi.health.api;

// One daily target, e.g. 6000 of 10000 steps. "achieved" is the badge in Today's Achievements.
public record Goal(String title, double value, int target, String unit, double percent, boolean achieved) {
}
