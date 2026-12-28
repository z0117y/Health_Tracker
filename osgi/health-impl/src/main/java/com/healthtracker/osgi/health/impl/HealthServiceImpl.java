package com.healthtracker.osgi.health.impl;

import com.healthtracker.osgi.core.api.AuthService;
import com.healthtracker.osgi.health.api.HealthRecord;
import com.healthtracker.osgi.health.api.HealthService;
import com.healthtracker.wellness.api.Wellness.*;
import com.healthtracker.wellness.logic.WearableImport;
import com.healthtracker.wellness.logic.WellnessReport;
import com.healthtracker.wellness.logic.WellnessRules;

import java.io.InputStream;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class HealthServiceImpl implements HealthService {
    private final Map<Long, Map<LocalDate, HealthRecord>> records = new HashMap<>();
    private final Map<Long, Goals> goals = new HashMap<>();
    private final Map<Long, Deque<Sync>> syncLogs = new HashMap<>();
    private final Supplier<AuthService> auth;
    private long nextId = 1;

    public HealthServiceImpl(Supplier<AuthService> auth) {
        this.auth = auth;
    }

    @Override
    public synchronized HealthRecord saveRecord(HealthRecord record) {
        long user = currentUserId();
        LocalDateTime time = record.getDate() == null ? LocalDateTime.now() : record.getDate();
        Day day = new Day(time.toLocalDate(), record.getSteps(), record.getCalories(), record.getHeartRate(),
                record.getSleep(), record.getWater());
        return save(user, record, day, time);
    }

    @Override
    public synchronized List<HealthRecord> getUserRecords() {
        return recordsFor(currentUserId()).values().stream()
                .sorted(Comparator.comparing(HealthRecord::getDate).reversed()).toList();
    }

    @Override
    public synchronized Goals getGoals() {
        return goals.getOrDefault(currentUserId(), Goals.DEFAULT);
    }

    @Override
    public synchronized Goals setGoals(Goals input) {
        long user = currentUserId();
        WellnessRules.validate(input);
        goals.put(user, input);
        return input;
    }

    @Override
    public synchronized Summary summary(int days) {
        List<Day> daily = getUserRecords().stream().map(record ->
                new Day(record.getDate().toLocalDate(), record.getSteps(), record.getCalories(),
                        record.getHeartRate(), record.getSleep(), record.getWater())).toList();
        return WellnessRules.summarize(daily, getGoals(), LocalDate.now(), days);
    }

    @Override
    public synchronized Sync importWearable(String filename, InputStream input) {
        long user = currentUserId();
        String format = WearableImport.format(filename);
        List<Day> days = WearableImport.read(format, input);
        int imported = 0;
        for (Day day : days) {
            if (!recordsFor(user).containsKey(day.date())) {
                save(user, new HealthRecord(), day, day.date().atStartOfDay());
                imported++;
            }
        }
        Sync result = new Sync(Instant.now(), format, imported, days.size() - imported);
        Deque<Sync> logs = syncLogs.computeIfAbsent(user, id -> new ArrayDeque<>());
        logs.addFirst(result);
        if (logs.size() > 20) logs.removeLast();
        return result;
    }

    @Override
    public synchronized List<Sync> getSyncLogs() {
        Deque<Sync> logs = syncLogs.get(currentUserId());
        return logs == null ? List.of() : List.copyOf(logs);
    }

    @Override
    public byte[] report(int days, String format) {
        Summary summary = summary(days);
        return switch (format) {
            case "csv" -> WellnessReport.csv(summary);
            case "pdf" -> WellnessReport.pdf(summary);
            default -> throw new IllegalArgumentException("Choose CSV or PDF.");
        };
    }

    private HealthRecord save(long user, HealthRecord saved, Day day, LocalDateTime time) {
        WellnessRules.validate(day);
        HealthRecord existing = recordsFor(user).get(day.date());
        saved.setId(existing == null ? nextId++ : existing.getId());
        saved.setUserId(user);
        saved.setDate(existing == null ? time : existing.getDate());
        saved.setSteps(day.steps());
        saved.setCalories(day.calories());
        saved.setHeartRate(day.heartRate());
        saved.setSleep(day.sleep());
        saved.setWater(day.water());
        recordsFor(user).put(day.date(), saved);
        return saved;
    }

    private Map<LocalDate, HealthRecord> recordsFor(long user) {
        return records.computeIfAbsent(user, id -> new HashMap<>());
    }

    private long currentUserId() {
        return auth.get().requireLogin().getId();
    }
}
