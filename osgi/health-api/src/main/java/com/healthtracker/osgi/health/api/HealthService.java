package com.healthtracker.osgi.health.api;

import java.util.List;

// OSGi service: save and list health records. Same two methods as the Spring Boot HealthService.
public interface HealthService {

    // Saves the record for the logged-in user. The date is now if it is not set.
    HealthRecord saveRecord(HealthRecord record);

    // The logged-in user's records, newest first
    List<HealthRecord> getUserRecords();
}
