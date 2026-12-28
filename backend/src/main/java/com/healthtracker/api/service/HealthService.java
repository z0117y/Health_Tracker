package com.healthtracker.api.service;

import com.healthtracker.api.dto.HealthRecordRequest;
import com.healthtracker.api.model.HealthRecord;
import com.healthtracker.api.model.User;
import com.healthtracker.api.model.WearableSync;
import com.healthtracker.api.model.WellnessGoals;
import com.healthtracker.api.repository.HealthRecordRepository;
import com.healthtracker.api.repository.UserRepository;
import com.healthtracker.api.repository.WearableSyncRepository;
import com.healthtracker.api.repository.WellnessGoalsRepository;
import com.healthtracker.wellness.api.Wellness.*;
import com.healthtracker.wellness.logic.WearableImport;
import com.healthtracker.wellness.logic.WellnessRules;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class HealthService {
    private final HealthRecordRepository records;
    private final UserRepository users;
    private final WellnessGoalsRepository goals;
    private final WearableSyncRepository syncLogs;
    private final CurrentUser currentUser;

    @Transactional
    public HealthRecord saveRecord(HealthRecordRequest request) {
        User user = lockCurrentUser();
        LocalDateTime timestamp = request.date() == null ? LocalDateTime.now() : request.date();
        LocalDate date = timestamp.toLocalDate();
        HealthRecord existing = records.findFirstByUserAndDateGreaterThanEqualAndDateLessThanOrderByDateDescIdDesc(
                user, date.atStartOfDay(), date.plusDays(1).atStartOfDay()).orElseGet(HealthRecord::new);
        Day day = new Day(date, value(request.steps(), existing.getSteps()),
                value(request.calories(), existing.getCalories()), value(request.heartRate(), existing.getHeartRate()),
                value(request.sleep(), existing.getSleep()), value(request.water(), existing.getWater()));
        return save(user, existing, day, existing.getDate() == null ? timestamp : existing.getDate());
    }

    public List<HealthRecord> getUserRecords() {
        return records.findByUserOrderByDateDescIdDesc(currentUser.get());
    }

    public Goals getGoals() {
        return goalsFor(currentUser.get());
    }

    @Transactional
    public Goals setGoals(Goals input) {
        WellnessRules.validate(input);
        User user = lockCurrentUser();
        goals.save(new WellnessGoals(user.getId(), input));
        return input;
    }

    @Transactional(readOnly = true)
    public Summary summary(int days) {
        User user = currentUser.get();
        List<Day> all = records.findByUserOrderByDateDescIdDesc(user).stream()
                .filter(record -> record.getDate() != null).map(HealthService::asDay).toList();
        return WellnessRules.summarize(all, goalsFor(user), LocalDate.now(), days);
    }

    @Transactional
    public Sync importWearable(String filename, InputStream input) {
        String format = WearableImport.format(filename);
        List<Day> batch = WearableImport.read(format, input);
        User user = lockCurrentUser();
        Set<LocalDate> dates = new HashSet<>();
        for (HealthRecord record : records.findByUserOrderByDateDescIdDesc(user)) {
            if (record.getDate() != null) dates.add(record.getDate().toLocalDate());
        }
        int imported = 0;
        for (Day day : batch) {
            if (dates.add(day.date())) {
                save(user, new HealthRecord(), day, day.date().atStartOfDay());
                imported++;
            }
        }
        Sync sync = new Sync(Instant.now(), format, imported, batch.size() - imported);
        syncLogs.save(new WearableSync(user.getId(), sync));
        return sync;
    }

    public List<Sync> getSyncLogs() {
        return syncLogs.findTop20ByUserIdOrderByIdDesc(currentUser.get().getId()).stream()
                .map(WearableSync::toSync).toList();
    }

    private User lockCurrentUser() {
        return users.lockForHealthUpdate(currentUser.get().getId()).orElseThrow();
    }

    private Goals goalsFor(User user) {
        return goals.findById(user.getId()).map(WellnessGoals::toGoals).orElse(Goals.DEFAULT);
    }

    private HealthRecord save(User user, HealthRecord record, Day day, LocalDateTime timestamp) {
        WellnessRules.validate(day);
        record.setUser(user);
        record.setDate(timestamp);
        record.setSteps(day.steps());
        record.setCalories(day.calories());
        record.setHeartRate(day.heartRate());
        record.setSleep(day.sleep());
        record.setWater(day.water());
        return records.save(record);
    }

    private static Day asDay(HealthRecord record) {
        return new Day(record.getDate().toLocalDate(), record.getSteps(), record.getCalories(),
                record.getHeartRate(), record.getSleep(), record.getWater());
    }

    private static <T> T value(T preferred, T existing) {
        return preferred == null ? existing : preferred;
    }
}
