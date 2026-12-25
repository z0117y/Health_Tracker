package com.healthtracker.osgi.health.shell;

import com.healthtracker.osgi.health.api.DashboardSummary;
import com.healthtracker.osgi.health.api.Goal;
import com.healthtracker.osgi.health.api.HealthCalculatorService;
import com.healthtracker.osgi.health.api.HealthRecord;
import com.healthtracker.osgi.health.api.HealthService;
import com.healthtracker.osgi.health.api.MetricSummary;
import org.osgi.util.tracker.ServiceTracker;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

// Gogo commands for the original dashboard and history pages, e.g. "health:history"
public class HealthCommands {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    static final String[] FUNCTIONS = {"usage", "save", "dashboard", "history"};

    private final ServiceTracker<HealthService, HealthService> healthTracker;
    private final ServiceTracker<HealthCalculatorService, HealthCalculatorService> calculatorTracker;

    HealthCommands(ServiceTracker<HealthService, HealthService> healthTracker,
                   ServiceTracker<HealthCalculatorService, HealthCalculatorService> calculatorTracker) {
        this.healthTracker = healthTracker;
        this.calculatorTracker = calculatorTracker;
    }

    public String usage() {
        return String.join("\n",
            "Health record commands (log in first with ht:login)",
            "  health:save <steps> <calories> <heartRate> <sleepHours> <waterMl>          save today's numbers",
            "  health:save <date> <steps> <calories> <heartRate> <sleepHours> <waterMl>   save for another day, e.g. 2026-12-24",
            "  health:dashboard                                                           goals, score and tips for my newest record",
            "  health:history                                                             my records, averages and trends");
    }

    public String save(int steps, int calories, int heartRate, double sleep, int water) {
        return run(() -> save(LocalDateTime.now(), steps, calories, heartRate, sleep, water));
    }

    public String save(String date, int steps, int calories, int heartRate, double sleep, int water) {
        return run(() -> save(LocalDate.parse(date).atTime(LocalTime.now()), steps, calories, heartRate, sleep, water));
    }

    private String save(LocalDateTime date, int steps, int calories, int heartRate, double sleep, int water) {
        HealthRecord r = new HealthRecord();
        r.setDate(date);
        r.setSteps(steps);
        r.setCalories(calories);
        r.setHeartRate(heartRate);
        r.setSleep(sleep);
        r.setWater(water);
        return "Saved record " + health().saveRecord(r).getId() + " for " + date.format(DATE);
    }

    public String dashboard() {
        return run(() -> {
            List<HealthRecord> records = health().getUserRecords();
            if (records.isEmpty()) {
                return "No records yet. Use health:save.";
            }
            HealthRecord r = records.get(0);
            DashboardSummary d = calculator().dashboard(r);
            StringBuilder out = new StringBuilder("Dashboard for " + r.getDate().format(DATE) + "\n");
            out.append("Goal progress ").append(d.goalProgressPct()).append("%, health score ")
                    .append(d.healthScore()).append("/10\n");
            out.append("Activity: ").append(d.activityLevel()).append(", hydration: ").append(d.hydrationStatus())
                    .append(", heart rate: ").append(r.getHeartRate()).append(" BPM (").append(d.heartRateZone())
                    .append("), sleep: ").append(d.sleepQuality()).append("\n\n");
            for (Goal g : d.goals()) {
                out.append(String.format("%-5s %-15s %8s / %-6d %-6s %6.1f%%%n", g.achieved() ? "[x]" : "[ ]",
                        g.title(), number(g.value()), g.target(), g.unit(), g.percent()));
            }
            out.append("\nInsights\n");
            d.insights().forEach(text -> out.append("- ").append(text).append("\n"));
            return out.toString();
        });
    }

    public String history() {
        return run(() -> {
            List<HealthRecord> records = health().getUserRecords();
            if (records.isEmpty()) {
                return "No records yet. Use health:save.";
            }
            StringBuilder out = new StringBuilder(String.format("%-17s %7s %9s %11s %6s %6s%n",
                    "Date", "Steps", "Calories", "Heart rate", "Sleep", "Water"));
            for (HealthRecord r : records) {
                out.append(String.format("%-17s %7d %9d %11d %6s %6d%n", r.getDate().format(DATE), r.getSteps(),
                        r.getCalories(), r.getHeartRate(), number(r.getSleep()), r.getWater()));
            }
            out.append("\nAverages (trend = newest 7 records against the 7 before)\n");
            for (MetricSummary m : calculator().history(records)) {
                out.append(String.format("%-11s %7d %-6s %s%n", m.name(), m.average(), m.unit(),
                        m.trendPct() == null ? "no trend yet" : String.format("%+d%%", m.trendPct())));
            }
            return out.toString();
        });
    }

    // 8.0 is shown as 8, 7.5 stays 7.5
    private String number(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    private HealthService health() {
        return find(healthTracker, "HealthService");
    }

    private HealthCalculatorService calculator() {
        return find(calculatorTracker, "HealthCalculatorService");
    }

    private <T> T find(ServiceTracker<T, T> tracker, String name) {
        T s = tracker.getService();
        if (s == null) {
            throw new IllegalStateException(name + " is not available. Is health-impl started?");
        }
        return s;
    }

    private interface Action {
        String call();
    }

    // Shows a short error instead of a long stack trace
    private String run(Action action) {
        try {
            return action.call();
        } catch (RuntimeException e) {
            return "Error: " + e.getMessage();
        }
    }
}
