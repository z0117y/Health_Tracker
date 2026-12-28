package com.healthtracker.api.dto;

import java.time.LocalDateTime;

public record HealthRecordRequest(LocalDateTime date, Integer steps, Integer calories, Integer heartRate,
                                  Double sleep, Integer water) {
}
