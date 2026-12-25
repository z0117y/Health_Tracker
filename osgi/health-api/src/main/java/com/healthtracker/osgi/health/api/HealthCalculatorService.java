package com.healthtracker.osgi.health.api;

import java.util.List;

// OSGi service: the numbers shown on the dashboard and history pages of the original app
public interface HealthCalculatorService {

    DashboardSummary dashboard(HealthRecord record);

    // Average and trend of each metric. The records must be newest first.
    List<MetricSummary> history(List<HealthRecord> records);
}
