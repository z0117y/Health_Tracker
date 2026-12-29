package com.healthtracker.api.service;

import com.healthtracker.api.dto.profile.BiometricsView;
import com.healthtracker.api.dto.workout.*;
import com.healthtracker.api.model.User;
import com.healthtracker.api.model.workout.*;
import com.healthtracker.api.repository.UserRepository;
import com.healthtracker.api.repository.workout.ExerciseRepository;
import com.healthtracker.api.repository.workout.RoutineRepository;
import com.healthtracker.api.repository.workout.WorkoutSessionRepository;
import com.healthtracker.api.workout.logic.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

// Module 3 (Workout). This class checks the input and the access rights, and loads and saves data.
// The real rules live in the plain Java classes in workout/logic, so the OSGi version can reuse them.
@Service
@RequiredArgsConstructor
public class WorkoutService {

    private static final int MAX_NAME_LENGTH = 100;

    private final ExerciseRepository exerciseRepository;
    private final RoutineRepository routineRepository;
    private final WorkoutSessionRepository sessionRepository;
    private final UserRepository userRepository;
    private final CurrentUser currentUser;
    private final ProfileService profileService;

    private final RoutineValidator validator = new RoutineValidator();
    private final CalorieCalculator calculator = new CalorieCalculator();
    private final ProgressAnalyser analyser = new ProgressAnalyser();
    private final RoutineRecommender recommender = new RoutineRecommender();

    // ---------- UC3.1 Search and Filter Exercises ----------

    // A filter that is null is not used
    public List<Exercise> getExercises(String name, MuscleGroup muscle, Difficulty difficulty, Equipment equipment,
                                       Double minMet, Double maxMet) {
        if (minMet != null && maxMet != null && minMet > maxMet) {
            throw badRequest("The minimum MET cannot be higher than the maximum MET");
        }
        String keyword = name == null ? "" : name.trim().toLowerCase();
        return exerciseRepository.findAll(Sort.by("name")).stream()
                .filter(e -> e.getName().toLowerCase().contains(keyword))
                .filter(e -> muscle == null || e.getMuscleGroup() == muscle)
                .filter(e -> difficulty == null || e.getDifficulty() == difficulty)
                .filter(e -> equipment == null || e.getEquipment() == equipment)
                .filter(e -> minMet == null || e.getMet() >= minMet)
                .filter(e -> maxMet == null || e.getMet() <= maxMet)
                .toList();
    }

    // ---------- UC3.2 Build Workout Routine ----------

    public List<Routine> getMyRoutines() {
        return routineRepository.findByUserIdOrderById(currentUser.get().getId());
    }

    public List<Routine> getStarterRoutines() {
        return routineRepository.findByUserIsNullOrderById();
    }

    @Transactional
    public RoutineResult createRoutine(RoutineRequest request) {
        Routine routine = new Routine();
        routine.setUser(currentUser.get());
        return saveRoutine(routine, request);
    }

    @Transactional
    public RoutineResult updateRoutine(Long id, RoutineRequest request) {
        Routine routine = myRoutine(id);
        if (routine.getAssignedBy() != null) {
            throw forbidden("This routine was assigned by your coach");
        }
        return saveRoutine(routine, request);
    }

    public void deleteRoutine(Long id) {
        routineRepository.delete(myRoutine(id));
    }

    // UC3.2 includes UC3.3: errors are never saved, warnings only after the user confirms
    private RoutineResult saveRoutine(Routine routine, RoutineRequest request) {
        checkName(request.name());
        if (request.goal() == null || request.difficulty() == null) {
            throw badRequest("Goal and difficulty are required");
        }
        List<RoutineItem> items = itemsOf(request.items());
        // Sorted from MONDAY to SUNDAY
        Set<DayOfWeek> restDays = new TreeSet<>(request.restDays() == null ? Set.of() : request.restDays());

        ValidationResult check = validator.validate(restDays, planOf(items));
        boolean needsConfirm = !check.warnings().isEmpty() && !request.confirmed();
        if (!check.errors().isEmpty() || needsConfirm) {
            return new RoutineResult(false, check.errors(), check.warnings(), null);
        }

        routine.setName(request.name().trim());
        routine.setGoal(request.goal());
        routine.setDifficulty(request.difficulty());
        routine.setRestDays(restDays.stream().map(DayOfWeek::name).collect(Collectors.joining(",")));
        routine.getItems().clear(); // orphanRemoval deletes the old items
        routine.getItems().addAll(items);
        return new RoutineResult(true, check.errors(), check.warnings(), routineRepository.save(routine));
    }

    private List<RoutineItem> itemsOf(List<RoutineItemRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            throw badRequest("Add at least one exercise");
        }
        List<RoutineItem> items = new ArrayList<>();
        for (RoutineItemRequest request : requests) {
            if (request == null || request.exerciseId() == null || request.trainingDay() == null) {
                throw badRequest("exerciseId and trainingDay are required");
            }
            checkSetsAndReps(request.sets(), request.reps());
            items.add(newItem(getExercise(request.exerciseId()), request.trainingDay(), request.sets(), request.reps()));
        }
        return items;
    }

    // ---------- UC3.4 Assign Routine to Member ----------

    // The member gets a copy, so later changes by the coach do not change it
    @Transactional
    public Routine assign(Long routineId, Long memberId) {
        User me = currentUser.get();
        if (!"COACH".equals(me.getRole())) {
            throw forbidden("Only a coach can assign a routine");
        }
        if (memberId == null) {
            throw badRequest("memberId is required");
        }
        Routine source = myRoutine(routineId);
        User member = userRepository.findById(memberId).orElse(null);
        if (member == null || !member.isCoachedBy(me)) {
            throw forbidden("This member is not assigned to you");
        }
        if (routineRepository.existsByUserIdAndSourceRoutineId(memberId, routineId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This member already has this routine");
        }

        Routine copy = new Routine();
        copy.setUser(member);
        copy.setAssignedBy(me);
        copy.setSourceRoutineId(source.getId());
        copy.setName(source.getName());
        copy.setGoal(source.getGoal());
        copy.setDifficulty(source.getDifficulty());
        copy.setRestDays(source.getRestDays());
        for (RoutineItem item : source.getItems()) {
            copy.getItems().add(newItem(item.getExercise(), item.getTrainingDay(), item.getSets(), item.getReps()));
        }
        return routineRepository.save(copy);
    }

    // ---------- UC3.5 Log Workout Session ----------

    @Transactional
    public WorkoutSession logSession(SessionRequest request) {
        User me = requireMember("Only a member can log a workout");
        LocalDate day = request.sessionDate() == null ? LocalDate.now() : request.sessionDate();
        if (day.isAfter(LocalDate.now())) {
            throw badRequest("The date cannot be in the future");
        }
        if (request.entries() == null || request.entries().isEmpty()) {
            throw badRequest("Add at least one exercise");
        }
        String routineName = null; // optional
        if (request.routineName() != null && !request.routineName().isBlank()) {
            checkName(request.routineName());
            routineName = request.routineName().trim();
        }
        double bodyWeight = bodyWeight(request.bodyWeightKg());
        List<WorkoutSession> before = sessionRepository.findByUserIdOrderBySessionDateDescIdDesc(me.getId());

        WorkoutSession session = new WorkoutSession();
        session.setUser(me);
        session.setSessionDate(day);
        session.setRoutineName(routineName);
        session.setBodyWeightKg(bodyWeight);
        for (SessionEntryRequest entry : request.entries()) {
            session.getEntries().add(newEntry(entry, bodyWeight, day, before));
        }
        session.setTotalCalories(calculator.total(session.getEntries().stream().map(SessionEntry::getCalories).toList()));
        return sessionRepository.save(session);
    }

    public List<WorkoutSession> getMySessions() {
        return sessionRepository.findByUserIdOrderBySessionDateDescIdDesc(currentUser.get().getId());
    }

    public void deleteSession(Long id) {
        User me = currentUser.get();
        WorkoutSession session = sessionRepository.findById(id)
                .filter(found -> found.getUser().getId().equals(me.getId())) // someone else's looks like "not found"
                .orElseThrow(() -> notFound("Session not found"));
        sessionRepository.delete(session);
    }

    // For Module 4: calories burned in all workouts of one day. No access check, so do not call it from a controller.
    public double caloriesBurned(Long userId, LocalDate date) {
        return calculator.total(sessionRepository.findByUserIdAndSessionDate(userId, date).stream()
                .map(WorkoutSession::getTotalCalories).toList());
    }

    private SessionEntry newEntry(SessionEntryRequest request, double bodyWeight, LocalDate day,
                                  List<WorkoutSession> before) {
        if (request == null || request.exerciseId() == null) {
            throw badRequest("exerciseId is required");
        }
        checkSetsAndReps(request.sets(), request.reps());
        checkRange("Weight", request.weightKg(), 0, 500, " kg");
        checkRange("Minutes", request.minutes(), 1, 300, "");

        Exercise exercise = getExercise(request.exerciseId());
        SessionEntry entry = new SessionEntry();
        entry.setExercise(exercise);
        entry.setSets(request.sets());
        entry.setReps(request.reps());
        entry.setWeightKg(request.weightKg());
        entry.setMinutes(request.minutes());
        entry.setCalories(calculator.calories(exercise, bodyWeight, request.minutes()));
        entry.setNewRecord(analyser.isNewRecord(exercise, resultOf(entry), day, resultsOf(exercise, before)));
        return entry;
    }

    // The typed weight, or else the latest weight in the biometric profile (Module 1)
    private double bodyWeight(Double typed) {
        Double weight = typed;
        if (weight == null) {
            BiometricsView profile = profileService.getMyBiometrics();
            weight = profile == null ? null : profile.weightKg();
        }
        if (weight == null) {
            throw badRequest("Enter your body weight, or fill in your biometric profile first");
        }
        checkRange("Body weight", weight, 30, 300, " kg");
        return weight;
    }

    // ---------- UC3.6 View Exercise Progress and Records ----------

    public List<Exercise> getMyLoggedExercises() {
        return loggedExercises(currentUser.get().getId());
    }

    public ProgressResponse getMyProgress(Long exerciseId) {
        return progress(currentUser.get().getId(), exerciseId);
    }

    public List<Exercise> getMemberLoggedExercises(Long memberId) {
        requireAccessTo(memberId);
        return loggedExercises(memberId);
    }

    public ProgressResponse getMemberProgress(Long memberId, Long exerciseId) {
        requireAccessTo(memberId);
        return progress(memberId, exerciseId);
    }

    private List<Exercise> loggedExercises(Long userId) {
        return sessionRepository.findByUserIdOrderBySessionDateDescIdDesc(userId).stream()
                .flatMap(session -> session.getEntries().stream())
                .map(SessionEntry::getExercise)
                .distinct()
                .sorted(Comparator.comparing(Exercise::getName))
                .toList();
    }

    // Always worked out from the saved sessions, so it is still correct after a session is deleted
    private ProgressResponse progress(Long userId, Long exerciseId) {
        Exercise exercise = getExercise(exerciseId);
        List<SessionResult> results = resultsOf(exercise,
                sessionRepository.findByUserIdOrderBySessionDateDescIdDesc(userId));
        List<ProgressPoint> history = results.stream()
                .sorted(Comparator.comparing(SessionResult::date).thenComparing(SessionResult::sessionId))
                .map(r -> new ProgressPoint(r.sessionId(), r.date(), analyser.volume(exercise, r)))
                .toList();
        return new ProgressResponse(exercise, analyser.analyse(exercise, results), history);
    }

    // A coach can open an assigned member. An admin can open any member.
    private void requireAccessTo(Long memberId) {
        User me = currentUser.get();
        User member = userRepository.findById(memberId).orElse(null);
        boolean allowed = "ADMIN".equals(me.getRole()) || (member != null && member.isCoachedBy(me));
        if (!allowed) {
            throw forbidden("This member is not assigned to you");
        }
        if (member == null) {
            throw notFound("Member not found");
        }
    }

    // ---------- UC3.7 Get Workout Recommendation ----------

    public Recommendation recommend(FitnessGoal goal) {
        User me = requireMember("Only a member can get a recommendation");
        List<Routine> routines = new ArrayList<>(getStarterRoutines());
        routines.addAll(routineRepository.findByUserIdOrderById(me.getId()));
        List<RoutineCandidate> candidates = routines.stream()
                .map(r -> new RoutineCandidate(r.getId(), r.getName(), r.getGoal(), r.getDifficulty(), planOf(r.getItems())))
                .toList();

        Map<MuscleGroup, LocalDate> lastTrained = new EnumMap<>(MuscleGroup.class);
        // Newest first, so the first date found for a muscle group is the last time it was trained
        for (WorkoutSession session : sessionRepository.findByUserIdOrderBySessionDateDescIdDesc(me.getId())) {
            for (SessionEntry entry : session.getEntries()) {
                lastTrained.putIfAbsent(entry.getExercise().getMuscleGroup(), session.getSessionDate());
            }
        }
        return recommender.recommend(goal, candidates, lastTrained, LocalDate.now());
    }

    // ---------- helpers: entities to the records of workout/logic ----------

    private List<PlannedExercise> planOf(List<RoutineItem> items) {
        return items.stream()
                .map(i -> new PlannedExercise(i.getExercise(), i.getTrainingDay(), i.getSets(), i.getReps()))
                .toList();
    }

    // The sessions with this exercise, each with only the entries of this exercise
    private List<SessionResult> resultsOf(Exercise exercise, List<WorkoutSession> sessions) {
        return sessions.stream()
                .map(s -> new SessionResult(s.getId(), s.getSessionDate(), s.getEntries().stream()
                        .filter(e -> e.getExercise().getId().equals(exercise.getId()))
                        .map(this::resultOf).toList()))
                .filter(result -> !result.entries().isEmpty())
                .toList();
    }

    private EntryResult resultOf(SessionEntry entry) {
        return new EntryResult(entry.getSets(), entry.getReps(), entry.getWeightKg(), entry.getMinutes());
    }

    // ---------- helpers: loading, access and input checks ----------

    private Exercise getExercise(Long id) {
        return exerciseRepository.findById(id).orElseThrow(() -> notFound("Exercise not found"));
    }

    // Starter routines and someone else's routines look like "not found"
    private Routine myRoutine(Long id) {
        User me = currentUser.get();
        return routineRepository.findById(id)
                .filter(found -> found.getUser() != null && found.getUser().getId().equals(me.getId()))
                .orElseThrow(() -> notFound("Routine not found"));
    }

    private RoutineItem newItem(Exercise exercise, DayOfWeek day, int sets, int reps) {
        RoutineItem item = new RoutineItem();
        item.setExercise(exercise);
        item.setTrainingDay(day);
        item.setSets(sets);
        item.setReps(reps);
        return item;
    }

    private User requireMember(String message) {
        User me = currentUser.get();
        if (!"USER".equals(me.getRole())) {
            throw forbidden(message);
        }
        return me;
    }

    private void checkName(String name) {
        if (name == null || name.isBlank()) {
            throw badRequest("Name is required");
        }
        if (name.trim().length() > MAX_NAME_LENGTH) {
            throw badRequest("Name must be at most " + MAX_NAME_LENGTH + " characters");
        }
    }

    private void checkSetsAndReps(int sets, int reps) {
        checkRange("Sets", sets, 1, 20, "");
        checkRange("Reps", reps, 1, 100, "");
    }

    private void checkRange(String name, double value, int min, int max, String unit) {
        if (!(value >= min && value <= max)) { // written this way so NaN is refused too
            throw badRequest(name + " must be between " + min + " and " + max + unit);
        }
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private ResponseStatusException forbidden(String message) {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, message);
    }

    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }
}
