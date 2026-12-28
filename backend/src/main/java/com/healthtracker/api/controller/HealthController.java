package com.healthtracker.api.controller;

import com.healthtracker.api.dto.HealthRecordRequest;
import com.healthtracker.api.model.HealthRecord;
import com.healthtracker.api.service.HealthService;
import com.healthtracker.wellness.api.Wellness.*;
import com.healthtracker.wellness.logic.WellnessReport;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class HealthController {
    private final HealthService healthService;

    @PostMapping("/records")
    public HealthRecord saveRecord(@RequestBody HealthRecordRequest record) {
        return healthService.saveRecord(record);
    }

    @GetMapping("/records")
    public List<HealthRecord> getRecords() {
        return healthService.getUserRecords();
    }

    @GetMapping("/goals")
    public Goals getGoals() {
        return healthService.getGoals();
    }

    @PutMapping("/goals")
    public Goals setGoals(@RequestBody Goals goals) {
        return healthService.setGoals(goals);
    }

    @GetMapping("/summary")
    public Summary summary(@RequestParam(defaultValue = "7") int days) {
        return healthService.summary(days);
    }

    @PostMapping(value = "/sync", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Sync sync(@RequestParam MultipartFile file) throws IOException {
        try (InputStream input = file.getInputStream()) {
            return healthService.importWearable(file.getOriginalFilename(), input);
        }
    }

    @GetMapping("/sync")
    public List<Sync> syncLogs() {
        return healthService.getSyncLogs();
    }

    @GetMapping("/report")
    public ResponseEntity<byte[]> report(@RequestParam(defaultValue = "7") int days,
                                         @RequestParam(defaultValue = "csv") String format) {
        Summary summary = healthService.summary(days);
        return switch (format) {
            case "csv" -> attachment("wellness-" + days + "d.csv", "text/csv", WellnessReport.csv(summary));
            case "pdf" -> attachment("wellness-" + days + "d.pdf", "application/pdf", WellnessReport.pdf(summary));
            default -> throw new IllegalArgumentException("Choose CSV or PDF.");
        };
    }

    private ResponseEntity<byte[]> attachment(String filename, String type, byte[] content) {
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(type))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .body(content);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> badInput(IllegalArgumentException error) {
        return ResponseEntity.badRequest().body(Map.of("message", error.getMessage()));
    }
}
