package com.healthtracker.api.controller;

import com.healthtracker.api.dto.profile.*;
import com.healthtracker.api.model.profile.BodyMeasurement;
import com.healthtracker.api.service.ProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class ProfileController {

    private final ProfileService profileService;

    // UC1.3 Manage Biometric Profile
    @GetMapping("/biometrics")
    public BiometricsView getBiometrics() {
        return profileService.getMyBiometrics();
    }

    @PutMapping("/biometrics")
    public BiometricsView saveBiometrics(@RequestBody BiometricsRequest request) {
        return profileService.saveMyBiometrics(request);
    }

    // UC1.4 Track Body Measurements
    @GetMapping("/measurements")
    public MeasurementHistory getMeasurements() {
        return profileService.getMyMeasurements();
    }

    @PostMapping("/measurements")
    public BodyMeasurement saveMeasurement(@RequestBody MeasurementRequest request) {
        return profileService.saveMeasurement(request);
    }

    @DeleteMapping("/measurements/{id}")
    public void deleteMeasurement(@PathVariable Long id) {
        profileService.deleteMeasurement(id);
    }

    // UC1.5 View Role-Aware Overview
    @GetMapping("/overview")
    public ProfileOverview getOverview() {
        return profileService.getMyOverview();
    }

    @GetMapping("/members/{id}")
    public ProfileOverview getMemberOverview(@PathVariable Long id) {
        return profileService.getMemberOverview(id);
    }
}
