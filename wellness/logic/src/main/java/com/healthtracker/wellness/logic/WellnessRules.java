package com.healthtracker.wellness.logic;

import com.healthtracker.wellness.api.Wellness.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

public final class WellnessRules {
    private WellnessRules() {
    }

    public static void validate(Day day) {
        if (day.date() == null || day.date().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Use today's date or an earlier date.");
        }
        range("Steps", day.steps(), 0, 100_000);
        range("Active calories (kcal)", day.calories(), 0, 10_000);
        if (day.heartRate() != 0) {
            range("Heart rate (BPM)", day.heartRate(), 25, 250);
        }
        range("Sleep (hours)", day.sleep(), 0, 24);
        range("Water (ml)", day.water(), 0, 15_000);
    }

    public static void validate(Goals goals) {
        if (goals == null || goals.daily() == null || goals.weekly() == null) {
            throw new IllegalArgumentException("Enter daily and weekly goals.");
        }
        validateTargets(goals.daily(), 1);
        validateTargets(goals.weekly(), 7);
    }

    private static void validateTargets(Targets targets, int days) {
        range("Target steps", targets.steps(), 1, 100_000 * days);
        range("Target calories (kcal)", targets.calories(), 1, 10_000 * days);
        range("Target sleep (hours)", targets.sleep(), 0.1, 24 * days);
        range("Target water (ml)", targets.water(), 1, 15_000 * days);
    }

    private static void range(String label, double value, double min, double max) {
        if (!Double.isFinite(value) || value < min || value > max) {
            throw new IllegalArgumentException(label + " must be between " + min + " and " + max + ".");
        }
    }

    public static int reportDays(int days) {
        if (days != 7 && days != 30) {
            throw new IllegalArgumentException("Choose a 7- or 30-day period.");
        }
        return days;
    }

    public static Summary summarize(List<Day> newestFirst, Goals goals, LocalDate today, int days) {
        LocalDate from = today.minusDays(reportDays(days) - 1L);
        NavigableMap<LocalDate, Day> byDate = new TreeMap<>();
        for (Day day : newestFirst) {
            if (!day.date().isAfter(today)) {
                byDate.putIfAbsent(day.date(), day);
            }
        }

        List<Day> records = List.copyOf(byDate.subMap(from, true, today, true).descendingMap().values());
        List<Day> prior = List.copyOf(byDate.subMap(from.minusDays(days), true, from, false).values());
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<Day> week = List.copyOf(byDate.tailMap(monday, true).values());
        Day todayRecord = byDate.get(today);
        List<Progress> daily = progress(todayRecord == null ? List.of() : List.of(todayRecord), goals.daily());
        double dailyPercent = daily.stream().mapToDouble(p -> Math.min(100, p.percent())).average().orElse(0);

        Targets targets = goals.daily();
        Streaks streaks = new Streaks(streak(byDate, today, d -> d.steps() >= targets.steps()),
                streak(byDate, today, d -> d.sleep() >= targets.sleep()),
                streak(byDate, today, d -> d.water() >= targets.water()));
        return new Summary(from, today, records, daily, round(dailyPercent), progress(week, goals.weekly()),
                streaks, alerts(byDate, records), trends(records, prior));
    }

    private static List<Progress> progress(List<Day> records, Targets targets) {
        return List.of(progress("Steps", "steps", records, Day::steps, targets.steps()),
                progress("Active calories", "kcal", records, Day::calories, targets.calories()),
                progress("Sleep", "hours", records, Day::sleep, targets.sleep()),
                progress("Water", "ml", records, Day::water, targets.water()));
    }

    private static Progress progress(String name, String unit, List<Day> records,
                                     ToDoubleFunction<Day> value, double target) {
        double total = records.stream().mapToDouble(value).sum();
        return new Progress(name, unit, round(total), target, round(total * 100 / target), total >= target);
    }

    private static int streak(NavigableMap<LocalDate, Day> records, LocalDate today, Predicate<Day> reached) {
        LocalDate date = records.containsKey(today) ? today : today.minusDays(1);
        int count = 0;
        while (records.containsKey(date) && reached.test(records.get(date))) {
            count++;
            date = date.minusDays(1);
        }
        return count;
    }

    private static List<Alert> alerts(NavigableMap<LocalDate, Day> byDate, List<Day> records) {
        List<Alert> alerts = new ArrayList<>();
        for (Day day : records) {
            int bpm = day.heartRate();
            if (bpm > 0 && (bpm < 60 || bpm > 100)) {
                alerts.add(new Alert(day.date(), "Heart rate outside the configured 60-100 BPM range (" + bpm + " BPM)."));
            }
            if (shortSleep(day) && shortSleep(byDate.get(day.date().minusDays(1)))
                    && shortSleep(byDate.get(day.date().minusDays(2)))
                    && !shortSleep(byDate.get(day.date().plusDays(1)))) {
                alerts.add(new Alert(day.date(), "Less than 6 hours of sleep on at least three consecutive days."));
            }
        }
        return List.copyOf(alerts);
    }

    private static boolean shortSleep(Day day) {
        return day != null && day.sleep() < 6;
    }

    private static List<Trend> trends(List<Day> records, List<Day> prior) {
        return List.of(trend("Steps", "steps", records, prior, Day::steps),
                trend("Active calories", "kcal", records, prior, Day::calories),
                trend("Heart rate", "BPM", records.stream().filter(d -> d.heartRate() > 0).toList(),
                        prior.stream().filter(d -> d.heartRate() > 0).toList(), Day::heartRate),
                trend("Sleep", "hours", records, prior, Day::sleep),
                trend("Water", "ml", records, prior, Day::water));
    }

    private static Trend trend(String label, String unit, List<Day> records, List<Day> prior,
                               ToDoubleFunction<Day> value) {
        double average = records.stream().mapToDouble(value).average().orElse(0);
        double previous = prior.stream().mapToDouble(value).average().orElse(0);
        Double change = previous == 0 || records.isEmpty() ? null : round((average - previous) * 100 / previous);
        return new Trend(label, unit, round(average), change);
    }

    private static double round(double value) {
        return Math.round(value * 10) / 10.0;
    }
}
