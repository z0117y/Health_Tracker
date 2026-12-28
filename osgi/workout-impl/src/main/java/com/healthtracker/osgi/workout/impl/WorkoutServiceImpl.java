package com.healthtracker.osgi.workout.impl;

import com.healthtracker.osgi.core.api.AuthService;
import com.healthtracker.osgi.core.api.Roles;
import com.healthtracker.osgi.core.api.User;
import com.healthtracker.osgi.profile.api.Biometrics;
import com.healthtracker.osgi.profile.api.ProfileService;
import com.healthtracker.osgi.workout.api.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

// Same rules as the Spring Boot WorkoutService, with the data kept in memory.
// The other services come from Suppliers, because their bundles can stop and start while this bundle runs.
public class WorkoutServiceImpl implements WorkoutService, WorkoutCalorieService {

    private static final int MAX_NAME_LENGTH = 100;

    private final Supplier<AuthService> auth;
    private final Supplier<ProfileService> profile;   // gives null when profile-impl is stopped

    private final RoutineValidator validator = new RoutineValidator();
    private final CalorieCalculator calculator = new CalorieCalculator();
    private final ProgressAnalyser analyser = new ProgressAnalyser();
    private final RoutineRecommender recommender = new RoutineRecommender();

    // In-memory "tables"
    private final Map<Long, Exercise> exercises = new ConcurrentHashMap<>();
    private final Map<Long, Routine> routines = new ConcurrentHashMap<>();
    private final Map<Long, WorkoutSession> sessions = new ConcurrentHashMap<>();
    private final AtomicLong nextRoutineId = new AtomicLong(1);
    private final AtomicLong nextSessionId = new AtomicLong(1);

    public WorkoutServiceImpl(Supplier<AuthService> auth, Supplier<ProfileService> profile) {
        this.auth = auth;
        this.profile = profile;
        SeedWorkouts.EXERCISES.forEach(e -> exercises.put(e.id(), e));
        for (Routine starter : SeedWorkouts.ROUTINES) {
            routines.put(starter.id(), starter);
            nextRoutineId.set(starter.id() + 1);
        }
    }

    @Override
    public long currentUserId() {
        return currentUser().getId();
    }

    // ---------- UC3.1 Search and Filter Exercises ----------

    @Override
    public List<Exercise> getExercises(String name, MuscleGroup muscle, Difficulty difficulty, Equipment equipment,
                                       Double minMet, Double maxMet) {
        currentUser();
        if (minMet != null && maxMet != null && minMet > maxMet) {
            throw new IllegalArgumentException("The minimum MET cannot be higher than the maximum MET");
        }
        String keyword = name == null ? "" : name.trim().toLowerCase();
        return exercises.values().stream()
                .filter(e -> e.name().toLowerCase().contains(keyword))
                .filter(e -> muscle == null || e.muscleGroup() == muscle)
                .filter(e -> difficulty == null || e.difficulty() == difficulty)
                .filter(e -> equipment == null || e.equipment() == equipment)
                .filter(e -> minMet == null || e.met() >= minMet)
                .filter(e -> maxMet == null || e.met() <= maxMet)
                .sorted(Comparator.comparing(Exercise::name))
                .toList();
    }

    // ---------- UC3.2 Build Workout Routine ----------

    @Override
    public List<Routine> getMyRoutines() {
        return routinesOf(currentUser().getId());
    }

    @Override
    public List<Routine> getStarterRoutines() {
        currentUser();
        return routinesOf(null);
    }

    @Override
    public RoutineResult createRoutine(RoutineRequest request, boolean confirmed) {
        return saveRoutine(null, request, confirmed);
    }

    @Override
    public RoutineResult updateRoutine(long routineId, RoutineRequest request, boolean confirmed) {
        if (myRoutine(routineId).coachName() != null) {
            throw new SecurityException("This routine was assigned by your coach");
        }
        return saveRoutine(routineId, request, confirmed);
    }

    // A member may also delete an assigned routine: it is their own copy, so the coach's original stays
    @Override
    public void deleteRoutine(long routineId) {
        routines.remove(myRoutine(routineId).id());
    }

    // UC3.2 includes UC3.3: errors are never saved, warnings only after the user confirms. id = null is a new routine.
    private RoutineResult saveRoutine(Long id, RoutineRequest request, boolean confirmed) {
        User me = currentUser();
        checkName(request.name());
        if (request.goal() == null || request.difficulty() == null) {
            throw new IllegalArgumentException("Goal and difficulty are required");
        }
        if (request.items() == null || request.items().isEmpty()) {
            throw new IllegalArgumentException("Add at least one exercise");
        }
        List<RoutineItem> items = request.items().stream()
                .map(i -> new RoutineItem(checkItem(i), i.day(), i.sets(), i.reps())).toList();
        // Sorted from MONDAY to SUNDAY
        Set<DayOfWeek> restDays = new TreeSet<>(request.restDays() == null ? Set.of() : request.restDays());

        ValidationResult check = validator.validate(restDays, planOf(items));
        boolean needsConfirm = !check.warnings().isEmpty() && !confirmed;
        if (!check.errors().isEmpty() || needsConfirm) {
            return new RoutineResult(false, check.errors(), check.warnings(), null);
        }

        Routine routine = new Routine(id == null ? nextRoutineId.getAndIncrement() : id, me.getId(), request.name().trim(),
                request.goal(), request.difficulty(), List.copyOf(restDays), items, null, null);
        routines.put(routine.id(), routine);
        return new RoutineResult(true, check.errors(), check.warnings(), routine);
    }

    @Override
    public Exercise checkItem(RoutineItemRequest item) {
        currentUser();
        if (item.day() == null) {
            throw new IllegalArgumentException("exerciseId and trainingDay are required");
        }
        checkSetsAndReps(item.sets(), item.reps());
        return getExercise(item.exerciseId());
    }

    // ---------- UC3.4 Assign Routine to Member ----------

    // The member gets a copy, so later changes by the coach do not change it
    @Override
    public Routine assignRoutine(long routineId, long memberId) {
        User me = currentUser();
        if (!Roles.COACH.equals(me.getRole())) {
            throw new SecurityException("Only a coach can assign a routine");
        }
        Routine source = myRoutine(routineId);
        // requireAccessTo also lets a coach open their own data, so check the coach as well
        if (!auth.get().requireAccessTo(memberId).isCoachedBy(me)) {
            throw new SecurityException("This member is not assigned to you");
        }
        if (routinesOf(memberId).stream().anyMatch(r -> Objects.equals(r.sourceRoutineId(), routineId))) {
            throw new IllegalStateException("This member already has this routine");
        }

        Routine copy = new Routine(nextRoutineId.getAndIncrement(), memberId, source.name(), source.goal(),
                source.difficulty(), source.restDays(), source.items(), me.fullName(), source.id());
        routines.put(copy.id(), copy);
        return copy;
    }

    // ---------- UC3.5 Log Workout Session ----------

    @Override
    public WorkoutSession logSession(LocalDate date, Double bodyWeightKg, List<SessionEntryRequest> requests) {
        User me = requireMember("Only a member can log a workout");
        LocalDate day = date == null ? LocalDate.now() : date;
        if (day.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("The date cannot be in the future");
        }
        if (requests == null || requests.isEmpty()) {
            throw new IllegalArgumentException("Add at least one exercise");
        }
        double bodyWeight = bodyWeight(bodyWeightKg);
        List<WorkoutSession> before = sessionsOf(me.getId());

        List<SessionEntry> entries = requests.stream().map(r -> newEntry(r, bodyWeight, day, before)).toList();
        WorkoutSession session = new WorkoutSession(nextSessionId.getAndIncrement(), me.getId(), day, bodyWeight,
                calculator.total(entries.stream().map(SessionEntry::calories).toList()), entries);
        sessions.put(session.id(), session);
        return session;
    }

    @Override
    public Exercise checkEntry(SessionEntryRequest entry) {
        requireMember("Only a member can log a workout");
        checkSetsAndReps(entry.sets(), entry.reps());
        checkRange("Weight", entry.weightKg(), 0, 500, " kg");
        checkRange("Minutes", entry.minutes(), 1, 300, "");
        return getExercise(entry.exerciseId());
    }

    @Override
    public List<WorkoutSession> getMySessions() {
        return sessionsOf(currentUser().getId());
    }

    @Override
    public void deleteSession(long sessionId) {
        long me = currentUser().getId();
        WorkoutSession session = sessions.get(sessionId);
        if (session == null || session.userId() != me) {   // someone else's looks like "not found"
            throw new IllegalArgumentException("Session not found");
        }
        sessions.remove(sessionId);
    }

    // WorkoutCalorieService, for other modules
    @Override
    public double caloriesBurned(long userId, LocalDate date) {
        return calculator.total(sessionsOf(userId).stream().filter(s -> s.date().equals(date))
                .map(WorkoutSession::totalCalories).toList());
    }

    private SessionEntry newEntry(SessionEntryRequest r, double bodyWeight, LocalDate day, List<WorkoutSession> before) {
        Exercise exercise = checkEntry(r);
        EntryResult result = new EntryResult(r.sets(), r.reps(), r.weightKg(), r.minutes());
        return new SessionEntry(exercise, r.sets(), r.reps(), r.weightKg(), r.minutes(),
                calculator.calories(exercise, bodyWeight, r.minutes()),
                analyser.isNewRecord(exercise, result, day, resultsOf(exercise, before)));
    }

    // The typed weight, or else the latest weight in the biometric profile (Module 1).
    // Without profile-impl the member can still log a session by typing the weight.
    private double bodyWeight(Double typed) {
        Double weight = typed;
        ProfileService profiles = profile.get();
        if (weight == null && profiles != null) {
            weight = profiles.getMyBiometrics().map(Biometrics::weightKg).orElse(null);
        }
        if (weight == null) {
            throw new IllegalArgumentException("Enter your body weight, or fill in your biometric profile first");
        }
        checkRange("Body weight", weight, 30, 300, " kg");
        return weight;
    }

    // ---------- UC3.6 View Exercise Progress and Records ----------

    @Override
    public List<Exercise> getMyLoggedExercises() {
        return loggedExercises(currentUser().getId());
    }

    @Override
    public ProgressResponse getMyProgress(long exerciseId) {
        return progress(currentUser().getId(), exerciseId);
    }

    @Override
    public List<Exercise> getMemberLoggedExercises(long memberId) {
        auth.get().requireAccessTo(memberId);
        return loggedExercises(memberId);
    }

    @Override
    public ProgressResponse getMemberProgress(long memberId, long exerciseId) {
        auth.get().requireAccessTo(memberId);
        return progress(memberId, exerciseId);
    }

    private List<Exercise> loggedExercises(long userId) {
        return sessionsOf(userId).stream()
                .flatMap(session -> session.entries().stream())
                .map(SessionEntry::exercise)
                .distinct()
                .sorted(Comparator.comparing(Exercise::name))
                .toList();
    }

    // Always worked out from the saved sessions, so it is still correct after a session is deleted
    private ProgressResponse progress(long userId, long exerciseId) {
        Exercise exercise = getExercise(exerciseId);
        List<SessionResult> results = resultsOf(exercise, sessionsOf(userId));
        List<ProgressPoint> history = results.stream()
                .sorted(Comparator.comparing(SessionResult::date).thenComparing(SessionResult::sessionId))
                .map(r -> new ProgressPoint(r.sessionId(), r.date(), analyser.volume(exercise, r)))
                .toList();
        return new ProgressResponse(exercise, analyser.analyse(exercise, results), history);
    }

    // ---------- UC3.7 Get Workout Recommendation ----------

    @Override
    public Recommendation recommend(FitnessGoal goal) {
        User me = requireMember("Only a member can get a recommendation");
        List<Routine> all = new ArrayList<>(routinesOf(null));
        all.addAll(routinesOf(me.getId()));
        List<RoutineCandidate> candidates = all.stream()
                .map(r -> new RoutineCandidate(r.id(), r.name(), r.goal(), r.difficulty(), planOf(r.items())))
                .toList();

        Map<MuscleGroup, LocalDate> lastTrained = new EnumMap<>(MuscleGroup.class);
        // Newest first, so the first date found for a muscle group is the last time it was trained
        for (WorkoutSession session : sessionsOf(me.getId())) {
            for (SessionEntry entry : session.entries()) {
                lastTrained.putIfAbsent(entry.exercise().muscleGroup(), session.date());
            }
        }
        return recommender.recommend(goal, candidates, lastTrained, LocalDate.now());
    }

    // ---------- helpers: to the records of the logic classes ----------

    private List<PlannedExercise> planOf(List<RoutineItem> items) {
        return items.stream().map(i -> new PlannedExercise(i.exercise(), i.day(), i.sets(), i.reps())).toList();
    }

    // The sessions with this exercise, each with only the entries of this exercise
    private List<SessionResult> resultsOf(Exercise exercise, List<WorkoutSession> list) {
        return list.stream()
                .map(s -> new SessionResult(s.id(), s.date(), s.entries().stream()
                        .filter(e -> e.exercise().id() == exercise.id())
                        .map(e -> new EntryResult(e.sets(), e.reps(), e.weightKg(), e.minutes())).toList()))
                .filter(result -> !result.entries().isEmpty())
                .toList();
    }

    // ---------- helpers: loading, access and input checks ----------

    // userId = null gives the starter routines
    private List<Routine> routinesOf(Long userId) {
        return routines.values().stream().filter(r -> Objects.equals(r.userId(), userId))
                .sorted(Comparator.comparing(Routine::id)).toList();
    }

    // Newest first. The date has no time, so the id decides on the same day.
    private List<WorkoutSession> sessionsOf(long userId) {
        return sessions.values().stream().filter(s -> s.userId() == userId)
                .sorted(Comparator.comparing(WorkoutSession::date).thenComparing(WorkoutSession::id).reversed()).toList();
    }

    private Exercise getExercise(long id) {
        Exercise exercise = exercises.get(id);
        if (exercise == null) {
            throw new IllegalArgumentException("Exercise not found");
        }
        return exercise;
    }

    // Starter routines and someone else's routines look like "not found"
    private Routine myRoutine(long id) {
        long me = currentUser().getId();
        Routine routine = routines.get(id);
        if (routine == null || !Objects.equals(routine.userId(), me)) {
            throw new IllegalArgumentException("Routine not found");
        }
        return routine;
    }

    private User currentUser() {
        return auth.get().requireLogin();
    }

    private User requireMember(String message) {
        User me = currentUser();
        if (!Roles.MEMBER.equals(me.getRole())) {
            throw new SecurityException(message);
        }
        return me;
    }

    private void checkName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Name is required");
        }
        if (name.trim().length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("Name must be at most " + MAX_NAME_LENGTH + " characters");
        }
    }

    private void checkSetsAndReps(int sets, int reps) {
        checkRange("Sets", sets, 1, 20, "");
        checkRange("Reps", reps, 1, 100, "");
    }

    private void checkRange(String name, double value, int min, int max, String unit) {
        if (!(value >= min && value <= max)) {   // written this way so NaN is refused too
            throw new IllegalArgumentException(name + " must be between " + min + " and " + max + unit);
        }
    }
}
