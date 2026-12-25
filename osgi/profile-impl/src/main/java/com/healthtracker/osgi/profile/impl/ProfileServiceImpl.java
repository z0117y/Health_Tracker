package com.healthtracker.osgi.profile.impl;

import com.healthtracker.osgi.core.api.AuditAction;
import com.healthtracker.osgi.core.api.AuditService;
import com.healthtracker.osgi.core.api.AuthService;
import com.healthtracker.osgi.core.api.Roles;
import com.healthtracker.osgi.core.api.User;
import com.healthtracker.osgi.core.api.UserService;
import com.healthtracker.osgi.profile.api.ActivityLevel;
import com.healthtracker.osgi.profile.api.Biometrics;
import com.healthtracker.osgi.profile.api.BodyCalculatorService;
import com.healthtracker.osgi.profile.api.Gender;
import com.healthtracker.osgi.profile.api.Measurement;
import com.healthtracker.osgi.profile.api.ProfileOverview;
import com.healthtracker.osgi.profile.api.ProfileService;
import com.healthtracker.osgi.profile.api.WeightProgress;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.function.Supplier;

// Same rules as the Spring Boot ProfileService, with the data kept in memory.
// The core services come from Suppliers, because core-impl can stop and start while this bundle runs.
public class ProfileServiceImpl implements ProfileService {

    private record Profile(double heightCm, LocalDate birthDate, Gender gender, ActivityLevel activityLevel) {
    }

    private final BodyCalculatorService calculator;
    private final Supplier<AuthService> auth;
    private final Supplier<UserService> users;
    private final Supplier<AuditService> audit;

    private final Map<Long, Profile> profiles = new ConcurrentHashMap<>();
    // user id -> date -> measurement. Sorted by date, so the last one is the current weight.
    private final Map<Long, NavigableMap<LocalDate, Measurement>> measurements = new ConcurrentHashMap<>();

    public ProfileServiceImpl(BodyCalculatorService calculator, Supplier<AuthService> auth,
                              Supplier<UserService> users, Supplier<AuditService> audit) {
        this.calculator = calculator;
        this.auth = auth;
        this.users = users;
        this.audit = audit;
    }

    // ---------- UC1.3 Manage Biometric Profile ----------

    @Override
    public Optional<Biometrics> getMyBiometrics() {
        return Optional.ofNullable(biometricsOf(requireMember().getId()));
    }

    @Override
    public Biometrics saveMyBiometrics(double heightCm, double weightKg, LocalDate birthDate,
                                       Gender gender, ActivityLevel activityLevel) {
        User me = requireMember();
        checkRange("Height", heightCm, 100, 250, "cm");
        checkWeight(weightKg);
        if (birthDate == null || gender == null || activityLevel == null) {
            throw new IllegalArgumentException("Date of birth, gender and activity level are required");
        }
        checkRange("Age", age(birthDate), 18, 100, "years");   // the formulas are for adults
        profiles.put(me.getId(), new Profile(heightCm, birthDate, gender, activityLevel));

        // A new weight goes into today's measurement, and keeps today's waist and body fat
        NavigableMap<LocalDate, Measurement> mine = measurementsOf(me.getId());
        if (mine.isEmpty() || mine.lastEntry().getValue().weightKg() != weightKg) {
            LocalDate today = LocalDate.now();
            Measurement old = mine.get(today);
            mine.put(today, new Measurement(today, weightKg, old == null ? null : old.waistCm(),
                    old == null ? null : old.bodyFatPct()));
        }
        audit.get().record(AuditAction.PROFILE_UPDATED, me.getEmail(), me.getEmail(), "Biometric profile saved");
        return biometricsOf(me.getId());
    }

    // ---------- UC1.4 Track Body Measurements ----------

    @Override
    public List<Measurement> getMyMeasurements() {
        return List.copyOf(measurementsOf(requireMember().getId()).values());
    }

    @Override
    public Optional<WeightProgress> getMyProgress() {
        return Optional.ofNullable(progressOf(requireMember().getId()));
    }

    @Override
    public void saveMeasurement(Measurement m) {
        User me = requireMember();
        if (m.measuredOn().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("The date cannot be in the future");
        }
        checkWeight(m.weightKg());
        if (m.waistCm() != null) {
            checkRange("Waist", m.waistCm(), 40, 200, "cm");
        }
        if (m.bodyFatPct() != null) {
            checkRange("Body fat", m.bodyFatPct(), 2, 70, "%");
        }
        measurementsOf(me.getId()).put(m.measuredOn(), m);
    }

    @Override
    public void deleteMeasurement(LocalDate day) {
        if (measurementsOf(requireMember().getId()).remove(day) == null) {
            throw new IllegalArgumentException("No measurement on " + day);
        }
    }

    // ---------- UC1.5 View Role-Aware Overview ----------

    @Override
    public ProfileOverview getMyOverview() {
        User me = auth.get().requireLogin();
        return switch (me.getRole()) {
            case Roles.MEMBER -> overviewOf(me);
            case Roles.COACH -> new ProfileOverview(me, null, null,
                    users.get().getMembersOf(me.getId()).stream().map(this::overviewOf).toList());
            default -> new ProfileOverview(me, null, null, List.of());
        };
    }

    @Override
    public ProfileOverview getMemberOverview(long memberId) {
        return overviewOf(auth.get().requireAccessTo(memberId));
    }

    // ---------- helpers ----------

    private ProfileOverview overviewOf(User member) {
        return new ProfileOverview(member, biometricsOf(member.getId()), progressOf(member.getId()), List.of());
    }

    private Biometrics biometricsOf(long userId) {
        Profile p = profiles.get(userId);
        if (p == null) {
            return null;
        }
        int age = age(p.birthDate());
        NavigableMap<LocalDate, Measurement> mine = measurementsOf(userId);
        if (mine.isEmpty()) {
            return new Biometrics(p.heightCm(), null, p.birthDate(), age, p.gender(), p.activityLevel(),
                    null, null, null, null);
        }
        double weight = mine.lastEntry().getValue().weightKg();
        double bmi = calculator.bmi(weight, p.heightCm());
        return new Biometrics(p.heightCm(), weight, p.birthDate(), age, p.gender(), p.activityLevel(),
                bmi, calculator.bmiCategory(bmi),
                calculator.bmr(weight, p.heightCm(), age, p.gender()),
                calculator.tdee(weight, p.heightCm(), age, p.gender(), p.activityLevel()));
    }

    private WeightProgress progressOf(long userId) {
        List<Measurement> list = List.copyOf(measurementsOf(userId).values());
        if (list.isEmpty()) {
            return null;
        }
        Measurement first = list.get(0);
        Measurement latest = list.get(list.size() - 1);
        Measurement previous = list.get(Math.max(0, list.size() - 2));
        return new WeightProgress(list.size(), first.measuredOn(), latest.measuredOn(), latest.weightKg(),
                change(first, latest), change(previous, latest));
    }

    private double change(Measurement from, Measurement to) {
        return Math.round((to.weightKg() - from.weightKg()) * 10) / 10.0;
    }

    private NavigableMap<LocalDate, Measurement> measurementsOf(long userId) {
        return measurements.computeIfAbsent(userId, id -> new ConcurrentSkipListMap<>());
    }

    private int age(LocalDate birthDate) {
        return Period.between(birthDate, LocalDate.now()).getYears();
    }

    private User requireMember() {
        User me = auth.get().requireLogin();
        if (!Roles.MEMBER.equals(me.getRole())) {
            throw new SecurityException("Only a member has a body profile");
        }
        return me;
    }

    private void checkWeight(double weightKg) {
        checkRange("Weight", weightKg, 30, 300, "kg");
    }

    private void checkRange(String name, double value, int min, int max, String unit) {
        if (!(value >= min && value <= max)) {   // written this way so NaN is refused too
            throw new IllegalArgumentException(name + " must be between " + min + " and " + max + " " + unit);
        }
    }
}
