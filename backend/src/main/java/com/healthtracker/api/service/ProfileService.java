package com.healthtracker.api.service;

import com.healthtracker.api.dto.account.UserView;
import com.healthtracker.api.dto.profile.*;
import com.healthtracker.api.model.AuditAction;
import com.healthtracker.api.model.User;
import com.healthtracker.api.model.profile.BiometricProfile;
import com.healthtracker.api.model.profile.BodyMeasurement;
import com.healthtracker.api.profile.logic.BodyCalculator;
import com.healthtracker.api.repository.UserRepository;
import com.healthtracker.api.repository.profile.BiometricProfileRepository;
import com.healthtracker.api.repository.profile.BodyMeasurementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;

// UC1.3 Biometric Profile, UC1.4 Body Measurements, UC1.5 Role-Aware Overview
@Service
@RequiredArgsConstructor
public class ProfileService {
    private final BiometricProfileRepository profileRepository;
    private final BodyMeasurementRepository measurementRepository;
    private final UserRepository userRepository;
    private final CurrentUser currentUser;
    private final AuditService auditService;
    private final BodyCalculator calculator = new BodyCalculator();

    // ---------- UC1.3 Manage Biometric Profile ----------

    // Null when the member has not filled it in yet
    public BiometricsView getMyBiometrics() {
        return biometricsOf(requireMember());
    }

    @Transactional
    public BiometricsView saveMyBiometrics(BiometricsRequest request) {
        User me = requireMember();
        checkRange("Height", request.heightCm(), 100, 250, "cm");
        checkWeight(request.weightKg());
        if (request.birthDate() == null || request.gender() == null || request.activityLevel() == null) {
            throw badRequest("Date of birth, gender and activity level are required");
        }
        checkRange("Age", age(request.birthDate()), 18, 100, "years"); // the formulas are for adults

        BiometricProfile profile = profileRepository.findByUserId(me.getId()).orElseGet(BiometricProfile::new);
        profile.setUser(me);
        profile.setHeightCm(request.heightCm());
        profile.setBirthDate(request.birthDate());
        profile.setGender(request.gender());
        profile.setActivityLevel(request.activityLevel());
        profileRepository.save(profile);

        // A new weight goes into today's measurement, and keeps today's waist and body fat
        BodyMeasurement latest = latest(measurementRepository.findByUserIdOrderByMeasuredOn(me.getId()));
        if (latest == null || latest.getWeightKg() != request.weightKg()) {
            BodyMeasurement today = measurementOn(me, LocalDate.now());
            today.setWeightKg(request.weightKg());
            measurementRepository.save(today);
        }
        auditService.record(AuditAction.PROFILE_UPDATED, me.getEmail(), me.getEmail(), "Biometric profile saved");
        return biometricsOf(me);
    }

    // ---------- UC1.4 Track Body Measurements ----------

    public MeasurementHistory getMyMeasurements() {
        List<BodyMeasurement> list = measurementRepository.findByUserIdOrderByMeasuredOn(requireMember().getId());
        return new MeasurementHistory(list, progressOf(list));
    }

    // Saving the same date again replaces that day's values
    public BodyMeasurement saveMeasurement(MeasurementRequest request) {
        User me = requireMember();
        LocalDate day = request.measuredOn() == null ? LocalDate.now() : request.measuredOn();
        if (day.isAfter(LocalDate.now())) {
            throw badRequest("The date cannot be in the future");
        }
        checkWeight(request.weightKg());
        if (request.waistCm() != null) {
            checkRange("Waist", request.waistCm(), 40, 200, "cm");
        }
        if (request.bodyFatPct() != null) {
            checkRange("Body fat", request.bodyFatPct(), 2, 70, "%");
        }
        BodyMeasurement m = measurementOn(me, day);
        m.setWeightKg(request.weightKg());
        m.setWaistCm(request.waistCm());
        m.setBodyFatPct(request.bodyFatPct());
        return measurementRepository.save(m);
    }

    public void deleteMeasurement(Long id) {
        User me = requireMember();
        BodyMeasurement m = measurementRepository.findById(id)
                .filter(found -> found.getUser().getId().equals(me.getId())) // someone else's looks like "not found"
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Measurement not found"));
        measurementRepository.delete(m);
    }

    // ---------- UC1.5 View Role-Aware Overview ----------

    public ProfileOverview getMyOverview() {
        User me = currentUser.get();
        return switch (me.getRole()) {
            case "USER" -> overviewOf(me);
            case "COACH" -> new ProfileOverview(UserView.of(me), null, null,
                    userRepository.findByCoachIdOrderById(me.getId()).stream().map(this::overviewOf).toList());
            default -> new ProfileOverview(UserView.of(me), null, null, List.of());
        };
    }

    // A coach opens one of their assigned members. An admin can open any member.
    public ProfileOverview getMemberOverview(Long memberId) {
        User me = currentUser.get();
        User member = userRepository.findById(memberId).orElse(null);
        boolean allowed = "ADMIN".equals(me.getRole()) || (member != null && member.isCoachedBy(me));
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This member is not assigned to you");
        }
        if (member == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Member not found");
        }
        return overviewOf(member);
    }

    // ---------- helpers ----------

    private ProfileOverview overviewOf(User member) {
        return new ProfileOverview(UserView.of(member), biometricsOf(member),
                progressOf(measurementRepository.findByUserIdOrderByMeasuredOn(member.getId())), List.of());
    }

    private BiometricsView biometricsOf(User user) {
        BiometricProfile p = profileRepository.findByUserId(user.getId()).orElse(null);
        if (p == null) {
            return null;
        }
        int age = age(p.getBirthDate());
        BodyMeasurement latest = latest(measurementRepository.findByUserIdOrderByMeasuredOn(user.getId()));
        if (latest == null) {
            return new BiometricsView(p.getHeightCm(), null, p.getBirthDate(), age, p.getGender(),
                    p.getActivityLevel(), null, null, null, null);
        }
        double weight = latest.getWeightKg();
        double bmi = calculator.bmi(weight, p.getHeightCm());
        return new BiometricsView(p.getHeightCm(), weight, p.getBirthDate(), age, p.getGender(), p.getActivityLevel(),
                bmi, calculator.bmiCategory(bmi),
                calculator.bmr(weight, p.getHeightCm(), age, p.getGender()),
                calculator.tdee(weight, p.getHeightCm(), age, p.getGender(), p.getActivityLevel()));
    }

    private WeightProgress progressOf(List<BodyMeasurement> list) {
        if (list.isEmpty()) {
            return null;
        }
        BodyMeasurement first = list.get(0);
        BodyMeasurement latest = latest(list);
        BodyMeasurement previous = list.get(Math.max(0, list.size() - 2));
        return new WeightProgress(list.size(), first.getMeasuredOn(), latest.getMeasuredOn(), latest.getWeightKg(),
                change(first, latest), change(previous, latest));
    }

    private double change(BodyMeasurement from, BodyMeasurement to) {
        return Math.round((to.getWeightKg() - from.getWeightKg()) * 10) / 10.0;
    }

    private BodyMeasurement latest(List<BodyMeasurement> oldestFirst) {
        return oldestFirst.isEmpty() ? null : oldestFirst.get(oldestFirst.size() - 1);
    }

    private BodyMeasurement measurementOn(User user, LocalDate day) {
        return measurementRepository.findByUserIdAndMeasuredOn(user.getId(), day).orElseGet(() -> {
            BodyMeasurement m = new BodyMeasurement();
            m.setUser(user);
            m.setMeasuredOn(day);
            return m;
        });
    }

    private int age(LocalDate birthDate) {
        return Period.between(birthDate, LocalDate.now()).getYears();
    }

    private User requireMember() {
        User me = currentUser.get();
        if (!"USER".equals(me.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only a member has a body profile");
        }
        return me;
    }

    private void checkWeight(double weightKg) {
        checkRange("Weight", weightKg, 30, 300, "kg");
    }

    private void checkRange(String name, double value, int min, int max, String unit) {
        if (!(value >= min && value <= max)) { // written this way so NaN is refused too
            throw badRequest(name + " must be between " + min + " and " + max + " " + unit);
        }
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
