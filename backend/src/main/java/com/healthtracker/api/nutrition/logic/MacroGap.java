package com.healthtracker.api.nutrition.logic;

// How one nutrient compares to its target (UC4.7).
// gap > 0 means still need more; gap < 0 means over the target.
// status is UNDER (below 90%), ON_TRACK (90% to 110%) or OVER (above 110%).
public record MacroGap(String nutrient, double target, double actual,
                       double gap, int percent, String status) {
}
