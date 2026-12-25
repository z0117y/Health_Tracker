package com.healthtracker.osgi.health.api;

// One card on the history page. trendPct compares the newest 7 records with the 7 before them,
// and is null when there are not enough records to compare.
public record MetricSummary(String name, String unit, long average, Long trendPct) {
}
