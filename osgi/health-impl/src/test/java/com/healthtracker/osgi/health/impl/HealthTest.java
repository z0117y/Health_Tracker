package com.healthtracker.osgi.health.impl;

import com.healthtracker.osgi.core.api.AuthService;
import com.healthtracker.osgi.core.api.User;
import com.healthtracker.osgi.health.api.DashboardSummary;
import com.healthtracker.osgi.health.api.HealthRecord;
import com.healthtracker.osgi.health.api.MetricSummary;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// The health rules without Felix. AuthService is a small fake that returns "current".
class HealthTest {
    private User current;
    private final AuthService auth = (AuthService) Proxy.newProxyInstance(AuthService.class.getClassLoader(),
            new Class<?>[]{AuthService.class}, (proxy, method, args) -> {
                if (current == null) {
                    throw new SecurityException("Please log in first");
                }
                return current;
            });
    private final HealthServiceImpl service = new HealthServiceImpl(() -> auth);
    private final HealthCalculator calculator = new HealthCalculator();

    private static User user(long id) {
        User u = new User();
        u.setId(id);
        return u;
    }

    private static HealthRecord record(int steps, int calories, int heartRate, double sleep, int water) {
        HealthRecord r = new HealthRecord();
        r.setSteps(steps);
        r.setCalories(calories);
        r.setHeartRate(heartRate);
        r.setSleep(sleep);
        r.setWater(water);
        return r;
    }

    @Test
    void eachUserSeesOnlyTheirOwnRecordsNewestFirst() {
        current = user(2);
        HealthRecord old = record(1000, 0, 0, 0, 0);
        old.setDate(LocalDateTime.now().minusDays(1));
        HealthRecord today = service.saveRecord(record(2000, 0, 0, 0, 0));
        service.saveRecord(old);
        assertEquals(List.of(today, old), service.getUserRecords());
        current = user(3);
        assertTrue(service.getUserRecords().isEmpty());
    }

    @Test
    void needsALogin() {
        assertThrows(SecurityException.class, () -> service.saveRecord(record(1, 1, 1, 1, 1)));
        assertThrows(SecurityException.class, service::getUserRecords);
    }

    @Test
    void theDashboardUsesTheSameFormulasAsTheWebPage() {
        DashboardSummary d = calculator.dashboard(record(8000, 2000, 72, 7.5, 2000));
        assertEquals(83, d.goalProgressPct());
        assertEquals("Moderate", d.activityLevel());
        assertEquals("Good", d.hydrationStatus());
        assertEquals(8, d.healthScore());
        assertEquals("Normal", d.heartRateZone());
        assertEquals("Optimal Sleep", d.sleepQuality());
        assertEquals("Almost there! Only 2000 steps to reach your goal", d.insights().get(0));
        assertTrue(d.goals().stream().noneMatch(g -> g.achieved()));
        assertEquals(10, calculator.dashboard(record(30000, 5000, 72, 8, 5000)).healthScore()); // never above 10
    }

    @Test
    void theTrendComparesTheNewestSevenWithTheSevenBefore() {
        List<HealthRecord> records = new ArrayList<>();
        for (int i = 0; i < 7; i++) records.add(record(6000, 0, 0, 0, 0));
        assertNull(calculator.history(records).get(0).trendPct()); // nothing to compare with yet
        for (int i = 0; i < 7; i++) records.add(record(4000, 0, 0, 0, 0));
        MetricSummary steps = calculator.history(records).get(0);
        assertEquals(5000, steps.average());
        assertEquals(50, steps.trendPct());
        assertNull(calculator.history(records).get(1).trendPct()); // no division by zero
    }
}
