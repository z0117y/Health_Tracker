package com.healthtracker.osgi.health.impl;

import com.healthtracker.osgi.core.api.AuthService;
import com.healthtracker.osgi.health.api.HealthRecord;
import com.healthtracker.osgi.health.api.HealthService;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

// Same rules as the Spring Boot HealthService. Records are kept in memory instead of PostgreSQL.
public class HealthServiceImpl implements HealthService {

    private final List<HealthRecord> records = new CopyOnWriteArrayList<>();
    private final AtomicLong nextId = new AtomicLong(1);
    private final Supplier<AuthService> auth;

    public HealthServiceImpl(Supplier<AuthService> auth) {
        this.auth = auth;
    }

    @Override
    public HealthRecord saveRecord(HealthRecord record) {
        record.setUserId(auth.get().requireLogin().getId());
        record.setId(nextId.getAndIncrement());
        if (record.getDate() == null) {
            record.setDate(LocalDateTime.now());
        }
        records.add(record);
        return record;
    }

    @Override
    public List<HealthRecord> getUserRecords() {
        long me = auth.get().requireLogin().getId();
        return records.stream()
                .filter(r -> r.getUserId() == me)
                .sorted(Comparator.comparing(HealthRecord::getDate).thenComparing(HealthRecord::getId).reversed())
                .toList();
    }
}
