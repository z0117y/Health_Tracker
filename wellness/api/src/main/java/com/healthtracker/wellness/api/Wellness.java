package com.healthtracker.wellness.api;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class Wellness {
    private Wellness() {
    }

    public static final String CSV_HEADER = "date,steps,calories,heartRate,sleep,water";

    public record Day(LocalDate date, int steps, int calories, int heartRate, double sleep, int water) {
    }

    public record Targets(int steps, int calories, double sleep, int water) {
    }

    public record Goals(Targets daily, Targets weekly) {
        public static final Goals DEFAULT = new Goals(new Targets(10_000, 2_500, 8, 2_500),
                new Targets(70_000, 17_500, 56, 17_500));
    }

    public record Progress(String metric, String unit, double actual, double target, double percent, boolean achieved) {
    }

    public record Alert(LocalDate date, String message) {
    }

    public record Streaks(int steps, int sleep, int water) {
    }

    public record Trend(String metric, String unit, double average, Double changePercent) {
    }

    public record Summary(LocalDate from, LocalDate through, List<Day> records, List<Progress> daily,
                          double dailyPercent, List<Progress> weekly, Streaks streaks, List<Alert> alerts,
                          List<Trend> trends) {
    }

    public record Sync(Instant at, String format, int imported, int skipped) {
    }
}
