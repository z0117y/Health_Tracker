package com.healthtracker.osgi.workout.impl;

import com.healthtracker.osgi.core.api.AuthService;
import com.healthtracker.osgi.core.api.Roles;
import com.healthtracker.osgi.core.api.User;
import com.healthtracker.osgi.profile.api.Biometrics;
import com.healthtracker.osgi.profile.api.ProfileService;
import com.healthtracker.osgi.workout.api.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.lang.reflect.Proxy;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static java.time.DayOfWeek.*;
import static org.junit.jupiter.api.Assertions.*;

// The workout rules without Felix. The other services are small fakes, because only their interfaces are known here.
class WorkoutServiceImplTest {
    // Ids of SeedWorkouts
    private static final long PUSH_UP = 1, BENCH = 2, ROW = 7, LUNGE = 11, LEG_PRESS = 12, SHOULDER_PRESS = 14, TRICEPS = 17, CRUNCH = 18, ROPE = 22;

    private final LocalDate today = LocalDate.now();
    private final User member = user(2, Roles.MEMBER);
    private final User coach = user(3, Roles.COACH);
    private final User stranger = user(4, Roles.MEMBER);
    private final User admin = user(1, Roles.ADMIN);
    private User current = member;
    private Double profileWeight = 68.0;
    private ProfileService profile;   // null = profile-impl is stopped
    private WorkoutServiceImpl service;

    @BeforeEach
    void setUp() {
        AuthService auth = fake(AuthService.class, (method, args) -> {
            if (current == null) {
                throw new SecurityException("Please log in first");
            }
            return method.equals("requireAccessTo") ? accessTo((Long) args[0]) : current;
        });
        profile = fake(ProfileService.class, (method, args) -> Optional.of(new Biometrics(
                175, profileWeight, today.minusYears(25), 25, null, null, null, null, null, null)));
        service = new WorkoutServiceImpl(() -> auth, () -> profile);
    }

    // Same rule as AuthServiceImpl.requireAccessTo
    private User accessTo(long id) {
        User found = List.of(member, coach, stranger, admin).stream().filter(u -> u.getId() == id).findFirst().orElse(null);
        if (current == admin || current == found || (found != null && found.isCoachedBy(current))) {
            return found;
        }
        throw new SecurityException("This member is not assigned to you");
    }

    private interface Answer { Object to(String method, Object[] args); }

    private static <T> T fake(Class<T> type, Answer answer) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (proxy, method, args) -> answer.to(method.getName(), args)));
    }

    private static User user(long id, String role) {
        User user = new User();
        user.setId(id);
        user.setRole(role);
        user.setFirstName(role + id);
        return user;
    }

    private static RoutineRequest routine(RoutineItemRequest... items) {
        return new RoutineRequest("Plan", FitnessGoal.BUILD_MUSCLE, Difficulty.BEGINNER, Set.of(SATURDAY, SUNDAY), List.of(items));
    }

    private static RoutineItemRequest item(long exercise, DayOfWeek day, int sets) {
        return new RoutineItemRequest(exercise, day, sets, 10);
    }

    // 3 sets of 10 in 20 minutes
    private static SessionEntryRequest entry(long exercise, double kg) {
        return new SessionEntryRequest(exercise, 3, 10, kg, 20);
    }

    private WorkoutSession log(int daysAgo, SessionEntryRequest... entries) {
        return service.logSession(today.minusDays(daysAgo), 68.0, List.of(entries));
    }

    private static void refused(Class<? extends RuntimeException> type, String message, Executable action) {
        assertEquals(message, assertThrows(type, action).getMessage());
    }

    private static void refused(String message, Executable action) {
        refused(IllegalArgumentException.class, message, action);
    }

    // ---------- Seed data and UC3.1 ----------

    @Test
    void everyStarterRoutineIsValid() {
        assertEquals(25, service.getExercises(null, null, null, null, null, null).size());
        assertEquals(6, service.getStarterRoutines().size());
        for (Routine r : service.getStarterRoutines()) {
            List<PlannedExercise> plan = r.items().stream()
                    .map(i -> new PlannedExercise(i.exercise(), i.day(), i.sets(), i.reps())).toList();
            assertEquals(new ValidationResult(List.of(), List.of()), new RoutineValidator().validate(r.restDays(), plan), r.name());
        }
    }

    @Test
    void exercisesCanBeFiltered() {
        assertEquals(List.of("Machine Chest Press", "Push Up"), service.getExercises(null, MuscleGroup.CHEST,
                Difficulty.BEGINNER, null, null, null).stream().map(Exercise::name).toList());
        assertEquals(2, service.getExercises("SQUAT", null, null, null, null, null).size());
        refused("The minimum MET cannot be higher than the maximum MET",
                () -> service.getExercises(null, null, null, null, 9.0, 5.0));
    }

    // ---------- UC3.2 and UC3.3 ----------

    @Test
    void warningsMustBeConfirmed() {
        RoutineRequest legs = routine(item(LUNGE, MONDAY, 3), item(LEG_PRESS, TUESDAY, 3));
        RoutineResult first = service.createRoutine(legs, false);
        assertFalse(first.saved());
        assertEquals(List.of("LEGS is trained on MONDAY and TUESDAY. Rest it for a day in between"), first.warnings());
        assertEquals(List.of(), service.getMyRoutines());
        assertTrue(service.createRoutine(legs, true).saved());
        assertEquals(1, service.getMyRoutines().size());
    }

    @Test
    void errorsAreNeverSaved() {
        assertEquals(List.of("SUNDAY is a rest day, but it has Push Up"),
                service.createRoutine(routine(item(PUSH_UP, SUNDAY, 3)), true).errors());
        assertTrue(service.createRoutine(routine(item(PUSH_UP, MONDAY, 10), item(BENCH, THURSDAY, 10)), false).saved());
        assertEquals(List.of("CHEST has 21 sets a week. The limit is 20"),
                service.createRoutine(routine(item(PUSH_UP, MONDAY, 10), item(BENCH, THURSDAY, 11)), true).errors());
        assertEquals(1, service.getMyRoutines().size());
    }

    @Test
    void aRoutineCanBeEditedAndDeletedByItsOwnerOnly() {
        long id = service.createRoutine(routine(item(PUSH_UP, MONDAY, 3)), false).routine().id();
        assertTrue(service.updateRoutine(id, routine(item(LUNGE, FRIDAY, 4)), false).saved());
        assertEquals("Lunge", service.getMyRoutines().get(0).items().get(0).exercise().name());
        current = stranger;
        refused("Routine not found", () -> service.updateRoutine(id, routine(item(LUNGE, FRIDAY, 4)), false));
        refused("Routine not found", () -> service.deleteRoutine(id));
        refused("Routine not found", () -> service.deleteRoutine(1));   // a starter routine
        current = member;
        service.deleteRoutine(id);
        assertEquals(List.of(), service.getMyRoutines());
    }

    // ---------- UC3.4 ----------

    @Test
    void aCoachAssignsOnlyToTheirOwnMemberAndOnlyOnce() {
        current = coach;
        long id = service.createRoutine(routine(item(PUSH_UP, MONDAY, 3)), false).routine().id();
        String notYours = "This member is not assigned to you";
        refused(SecurityException.class, notYours, () -> service.assignRoutine(id, 2));
        member.setCoachId(3L);
        long copy = service.assignRoutine(id, 2).id();
        refused(IllegalStateException.class, "This member already has this routine", () -> service.assignRoutine(id, 2));
        refused(SecurityException.class, notYours, () -> service.assignRoutine(id, 4));
        refused(SecurityException.class, notYours, () -> service.assignRoutine(id, 3));   // the coach

        current = member;
        assertEquals("COACH3", service.getMyRoutines().get(0).coachName());
        refused(SecurityException.class, "This routine was assigned by your coach",
                () -> service.updateRoutine(copy, routine(item(LUNGE, FRIDAY, 4)), false));
        service.deleteRoutine(copy);   // allowed, and the coach keeps the original
        assertEquals(List.of(), service.getMyRoutines());
        current = coach;
        assertEquals(1, service.getMyRoutines().size());
        assertDoesNotThrow(() -> service.assignRoutine(id, 2));   // can be assigned again
    }

    @Test
    void onlyACoachCanAssignAndOnlyTheirOwnRoutine() {
        member.setCoachId(3L);
        long id = service.createRoutine(routine(item(PUSH_UP, MONDAY, 3)), false).routine().id();
        refused(SecurityException.class, "Only a coach can assign a routine", () -> service.assignRoutine(id, 2));
        current = coach;
        refused("Routine not found", () -> service.assignRoutine(id, 2));
    }

    // ---------- UC3.5 ----------

    @Test
    void givesTheSameCaloriesAsSpringBoot() {
        assertEquals(79.3, log(0, entry(BENCH, 60)).totalCalories());
        WorkoutSession two = log(0, entry(BENCH, 60), new SessionEntryRequest(ROPE, 1, 1, 0, 10));
        assertEquals(124.7, two.entries().get(1).calories());
        assertEquals(204.0, two.totalCalories());
        assertEquals(283.3, service.caloriesBurned(2, today));
        assertEquals(0, service.caloriesBurned(2, today.minusDays(1)));
    }

    @Test
    void aBetterResultIsARecordButTheFirstAndAnEqualOneAreNot() {
        assertFalse(log(2, entry(BENCH, 60)).entries().get(0).newRecord());
        assertTrue(log(1, entry(BENCH, 65)).entries().get(0).newRecord());
        assertFalse(log(0, entry(BENCH, 65)).entries().get(0).newRecord());
    }

    @Test
    void theBodyWeightComesFromTheProfileOrMustBeTyped() {
        String ask = "Enter your body weight, or fill in your biometric profile first";
        List<SessionEntryRequest> bench = List.of(entry(BENCH, 60));
        assertEquals(68, service.logSession(today, null, bench).bodyWeightKg());
        profileWeight = null;   // all measurements were deleted
        refused(ask, () -> service.logSession(today, null, bench));
        profile = null;         // profile-impl is stopped
        refused(ask, () -> service.logSession(today, null, bench));
        assertEquals(79.3, service.logSession(today, 68.0, bench).totalCalories());
    }

    @Test
    void theInputLimitsAreChecked() {
        for (int sets : new int[]{1, 20}) {
            service.checkItem(new RoutineItemRequest(BENCH, MONDAY, sets, 10));
            service.checkEntry(new SessionEntryRequest(BENCH, sets, 10, 60, 20));
        }
        for (int sets : new int[]{0, 21}) {
            refused("Sets must be between 1 and 20", () -> service.createRoutine(routine(item(BENCH, MONDAY, sets)), false));
            refused("Sets must be between 1 and 20", () -> log(0, new SessionEntryRequest(BENCH, sets, 10, 60, 20)));
        }
        for (int reps : new int[]{1, 100}) {
            service.checkItem(new RoutineItemRequest(BENCH, MONDAY, 3, reps));
            service.checkEntry(new SessionEntryRequest(BENCH, 3, reps, 60, 20));
        }
        for (int reps : new int[]{0, 101}) {
            refused("Reps must be between 1 and 100", () -> service.checkItem(new RoutineItemRequest(BENCH, MONDAY, 3, reps)));
            refused("Reps must be between 1 and 100", () -> log(0, new SessionEntryRequest(BENCH, 3, reps, 60, 20)));
        }
        for (double kg : new double[]{0, 500}) {
            service.checkEntry(entry(BENCH, kg));
        }
        for (double kg : new double[]{-0.1, 500.1, Double.NaN}) {
            refused("Weight must be between 0 and 500 kg", () -> log(0, entry(BENCH, kg)));
        }
        for (int minutes : new int[]{1, 300}) {
            service.checkEntry(new SessionEntryRequest(BENCH, 3, 10, 60, minutes));
        }
        for (int minutes : new int[]{0, 301}) {
            refused("Minutes must be between 1 and 300", () -> log(0, new SessionEntryRequest(BENCH, 3, 10, 60, minutes)));
        }
        for (double weight : new double[]{30, 300}) {
            service.logSession(today, weight, List.of(entry(BENCH, 60)));
        }
        for (double weight : new double[]{29.9, 300.1}) {
            refused("Body weight must be between 30 and 300 kg", () -> service.logSession(today, weight, List.of(entry(BENCH, 60))));
        }
        refused("The date cannot be in the future", () -> log(-1, entry(BENCH, 60)));
        refused("Add at least one exercise", () -> log(0));
        refused("Add at least one exercise", () -> service.createRoutine(routine(), false));
        refused("Exercise not found", () -> log(0, entry(99, 60)));
        RoutineItemRequest[] items = {item(BENCH, MONDAY, 3)};
        refused("Name is required", () -> service.createRoutine(named(" ", items), false));
        refused("Name must be at most 100 characters", () -> service.createRoutine(named("n".repeat(101), items), false));
        assertTrue(service.createRoutine(named("n".repeat(100), items), false).saved());
    }

    private static RoutineRequest named(String name, RoutineItemRequest... items) {
        return new RoutineRequest(name, FitnessGoal.STAY_FIT, Difficulty.BEGINNER, Set.of(SUNDAY), List.of(items));
    }

    // ---------- UC3.6 ----------

    @Test
    void progressIsWorkedOutFromTheSavedSessions() {
        log(6, entry(BENCH, 50));
        log(4, entry(BENCH, 55));
        assertEquals(Trend.NOT_ENOUGH_DATA, service.getMyProgress(BENCH).progress().trend());
        long last = log(2, entry(BENCH, 60)).id();
        ProgressResponse p = service.getMyProgress(BENCH);
        assertEquals(new ExerciseProgress(60, 80.0, Trend.PROGRESSING, "Good progress. Keep the same plan."), p.progress());
        assertEquals(List.of(1500.0, 1650.0, 1800.0), p.history().stream().map(ProgressPoint::volume).toList());
        assertEquals(last, service.getMySessions().get(0).id());   // newest first

        current = stranger;
        refused("Session not found", () -> service.deleteSession(last));
        current = member;
        service.deleteSession(last);
        assertEquals(55, service.getMyProgress(BENCH).progress().best());
    }

    @Test
    void onlyTheAssignedCoachAndAnAdminSeeAMembersProgress() {
        log(0, entry(BENCH, 60));
        for (User user : List.of(coach, stranger)) {
            current = user;
            refused(SecurityException.class, "This member is not assigned to you", () -> service.getMemberProgress(2, BENCH));
            refused(SecurityException.class, "This member is not assigned to you", () -> service.getMemberLoggedExercises(2));
        }
        member.setCoachId(3L);
        for (User user : List.of(coach, admin)) {
            current = user;
            assertEquals(60, service.getMemberProgress(2, BENCH).progress().best());
            assertEquals(1, service.getMemberLoggedExercises(2).size());
        }
    }

    // ---------- UC3.7 ----------

    @Test
    void recommendsWhatHasRestedOrARestDay() {
        assertEquals("Full Body Basics", service.recommend(FitnessGoal.STAY_FIT).days().get(0).routineName());
        log(10, entry(BENCH, 60), entry(ROW, 50), entry(LEG_PRESS, 80), entry(SHOULDER_PRESS, 10), entry(CRUNCH, 0),
                entry(TRICEPS, 20));
        RecommendedDay day = service.recommend(FitnessGoal.BUILD_MUSCLE).days().get(0);
        assertEquals("Push Pull Legs", day.routineName());
        assertEquals(7, day.daysRested());   // more than 7 days counts as 7, but the text shows the real days
        assertTrue(day.reason().endsWith("rested for 10 days"), day.reason());

        log(1, entry(BENCH, 60), entry(ROW, 50), entry(LEG_PRESS, 80), entry(SHOULDER_PRESS, 10), entry(CRUNCH, 0));
        assertEquals(new Recommendation(true, "Your muscles are still recovering. Take a rest day.", List.of()),
                service.recommend(FitnessGoal.STAY_FIT));
    }

    // ---------- Access ----------

    @Test
    void loggingAndRecommendationsAreForMembersOnly() {
        for (User user : List.of(coach, admin)) {
            current = user;
            refused(SecurityException.class, "Only a member can log a workout", () -> log(0, entry(BENCH, 60)));
            refused(SecurityException.class, "Only a member can get a recommendation", () -> service.recommend(FitnessGoal.STAY_FIT));
        }
        current = null;
        assertThrows(SecurityException.class, () -> service.currentUserId());
        assertThrows(SecurityException.class, () -> service.getExercises(null, null, null, null, null, null));
        assertThrows(SecurityException.class, () -> service.getStarterRoutines());
        assertThrows(SecurityException.class, () -> log(0, entry(BENCH, 60)));
    }
}
