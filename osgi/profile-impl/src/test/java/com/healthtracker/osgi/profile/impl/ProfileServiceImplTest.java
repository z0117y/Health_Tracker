package com.healthtracker.osgi.profile.impl;

import com.healthtracker.osgi.core.api.AuditAction;
import com.healthtracker.osgi.core.api.AuditService;
import com.healthtracker.osgi.core.api.AuthService;
import com.healthtracker.osgi.core.api.Roles;
import com.healthtracker.osgi.core.api.User;
import com.healthtracker.osgi.core.api.UserService;
import com.healthtracker.osgi.profile.api.ActivityLevel;
import com.healthtracker.osgi.profile.api.Biometrics;
import com.healthtracker.osgi.profile.api.Gender;
import com.healthtracker.osgi.profile.api.Measurement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// The profile rules without Felix. The core services are small fakes, because only their interfaces are known here.
class ProfileServiceImplTest {
    private final LocalDate today = LocalDate.now();
    private final User member = new User();
    private final User coach = new User();
    private User current = member;
    private AuditAction lastAction;
    private ProfileServiceImpl service;

    @BeforeEach
    void setUp() {
        member.setId(2);
        member.setCoachId(3L);
        coach.setId(3);
        coach.setRole(Roles.COACH);
        AuthService auth = fake(AuthService.class, method -> current); // requireLogin()
        UserService users = fake(UserService.class, method -> List.of(member)); // getMembersOf()
        AuditService audit = fake(AuditService.class, method -> { lastAction = AuditAction.PROFILE_UPDATED; return null; });
        service = new ProfileServiceImpl(new BodyCalculator(), () -> auth, () -> users, () -> audit);
    }

    private interface Answer { Object to(String method); }

    private static <T> T fake(Class<T> type, Answer answer) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (proxy, method, args) -> answer.to(method.getName())));
    }

    private Biometrics save(double weight) {
        return service.saveMyBiometrics(175, weight, today.minusYears(25), Gender.MALE, ActivityLevel.MODERATE);
    }

    @Test
    void givesTheSameNumbersAsSpringBoot() {
        Biometrics b = save(70);
        assertEquals(22.9, b.bmi());
        assertEquals("NORMAL", b.bmiCategory());
        assertEquals(1674, b.bmr());
        assertEquals(2594, b.tdee());
        assertEquals(AuditAction.PROFILE_UPDATED, lastAction);
    }

    @Test
    void refusesValuesOutsideTheLimits() {
        assertThrows(IllegalArgumentException.class, () -> save(301));
        assertThrows(IllegalArgumentException.class, () -> service.saveMyBiometrics(175, 70,
                today.minusYears(18).plusDays(1), Gender.MALE, ActivityLevel.LIGHT));
        assertThrows(IllegalArgumentException.class, () -> service.saveMeasurement(new Measurement(today.plusDays(1), 70, null, null)));
        assertThrows(IllegalArgumentException.class, () -> service.saveMeasurement(new Measurement(today, 70, 39.0, null)));
        assertThrows(IllegalArgumentException.class, () -> service.saveMeasurement(new Measurement(today, 70, null, 71.0)));
    }

    @Test
    void theNewestDateIsTheCurrentWeight() {
        save(70);
        service.saveMeasurement(new Measurement(today.minusDays(10), 75, null, null));
        assertEquals(70, service.getMyBiometrics().orElseThrow().weightKg());
        assertEquals(-5, service.getMyProgress().orElseThrow().changeSinceFirst());
        service.deleteMeasurement(today);
        assertEquals(75, service.getMyBiometrics().orElseThrow().weightKg());
        service.deleteMeasurement(today.minusDays(10));
        assertNull(service.getMyBiometrics().orElseThrow().bmi());
    }

    @Test
    void aNewProfileWeightKeepsTodaysWaist() {
        service.saveMeasurement(new Measurement(today, 80, 85.0, null));
        save(79);
        assertEquals(List.of(new Measurement(today, 79, 85.0, null)), service.getMyMeasurements());
    }

    @Test
    void aCoachGetsTheirMembersButHasNoBodyProfile() {
        save(70);
        current = coach;
        assertEquals(22.9, service.getMyOverview().members().get(0).biometrics().bmi());
        assertThrows(SecurityException.class, () -> service.getMyBiometrics());
    }
}
