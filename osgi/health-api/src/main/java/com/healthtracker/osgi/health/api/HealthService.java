package com.healthtracker.osgi.health.api;

import com.healthtracker.wellness.api.Wellness.Goals;
import com.healthtracker.wellness.api.Wellness.Summary;
import com.healthtracker.wellness.api.Wellness.Sync;

import java.io.InputStream;
import java.util.List;

public interface HealthService {
    // Saves or updates one day for the logged-in user. A missing date means today.
    HealthRecord saveRecord(HealthRecord record);

    List<HealthRecord> getUserRecords();

    Goals getGoals();

    Goals setGoals(Goals goals);

    Summary summary(int days);

    Sync importWearable(String filename, InputStream input);

    List<Sync> getSyncLogs();

    byte[] report(int days, String format);
}
