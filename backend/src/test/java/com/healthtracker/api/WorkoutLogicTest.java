package com.healthtracker.api;

import com.healthtracker.api.workout.logic.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static java.time.DayOfWeek.*;
import static org.junit.jupiter.api.Assertions.*;

// The rules of Module 3. Expected values are worked out by hand from the formulas
class WorkoutLogicTest {
    private static final LocalDate TODAY = LocalDate.of(2027, 1, 4);

    private final RoutineValidator validator = new RoutineValidator();
    private final CalorieCalculator calculator = new CalorieCalculator();
    private final ProgressAnalyser analyser = new ProgressAnalyser();
    private final RoutineRecommender recommender = new RoutineRecommender();

    private final ExerciseInfo pushUp = exercise("Push Up", MuscleGroup.CHEST, Equipment.BODYWEIGHT, 3.8);
    private final ExerciseInfo benchPress = exercise("Bench Press", MuscleGroup.CHEST, Equipment.BARBELL, 3.5);
    private final ExerciseInfo squat = exercise("Barbell Squat", MuscleGroup.LEGS, Equipment.BARBELL, 5.0);
    private final ExerciseInfo ropeJumping = exercise("Rope Jumping", MuscleGroup.CARDIO, Equipment.OTHER, 11.0);

    // ---------- UC3.3 RoutineValidator ----------

    @Test
    void aGoodRoutineHasNoProblems() {
        ValidationResult result = validator.validate(Set.of(SUNDAY), List.of(item(pushUp, MONDAY, 3), item(squat, TUESDAY, 3)));
        assertEquals(new ValidationResult(List.of(), List.of()), result);
    }

    @Test
    void aRoutineNeedsARestDay() {
        ValidationResult result = validator.validate(Set.of(), List.of(item(pushUp, MONDAY, 3)));
        assertEquals(List.of("Choose at least one rest day"), result.errors());
    }

    @Test
    void anExerciseOnARestDayIsAnError() {
        ValidationResult result = validator.validate(Set.of(MONDAY), List.of(item(pushUp, MONDAY, 3)));
        assertEquals(List.of("MONDAY is a rest day, but it has Push Up"), result.errors());
    }

    @Test
    void twentySetsAWeekIsAllowedButTwentyOneIsNot() {
        assertEquals(List.of(), validator.validate(Set.of(SUNDAY),
                List.of(item(pushUp, MONDAY, 10), item(benchPress, THURSDAY, 10))).errors());
        assertEquals(List.of("CHEST has 21 sets a week. The limit is 20"), validator.validate(Set.of(SUNDAY),
                List.of(item(pushUp, MONDAY, 10), item(benchPress, THURSDAY, 11))).errors());
    }

    @Test
    void cardioHasNoLimitAndNeedsNoRestInBetween() {
        ValidationResult result = validator.validate(Set.of(SUNDAY),
                List.of(item(ropeJumping, MONDAY, 20), item(ropeJumping, TUESDAY, 20)));
        assertEquals(new ValidationResult(List.of(), List.of()), result);
    }

    @Test
    void theSameMuscleOnTwoDaysInARowIsAWarning() {
        ValidationResult result = validator.validate(Set.of(SUNDAY), List.of(item(squat, MONDAY, 3), item(squat, TUESDAY, 3)));
        assertEquals(List.of(), result.errors());
        assertEquals(List.of("LEGS is trained on MONDAY and TUESDAY. Rest it for a day in between"), result.warnings());
    }

    @Test
    void sundayThenMondayIsAlsoTwoDaysInARow() {
        ValidationResult result = validator.validate(Set.of(SATURDAY), List.of(item(squat, MONDAY, 3), item(squat, SUNDAY, 3)));
        assertEquals(List.of("LEGS is trained on SUNDAY and MONDAY. Rest it for a day in between"), result.warnings());
    }

    // The muscle groups and sets of the starter routines in the plan
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Full Body Basics     | MONDAY CHEST 3, MONDAY LEGS 3, MONDAY CORE 3, WEDNESDAY BACK 3, WEDNESDAY LEGS 3, WEDNESDAY SHOULDERS 3, FRIDAY CHEST 3, FRIDAY LEGS 3, FRIDAY CORE 3",
            "Push Pull Legs       | MONDAY CHEST 4, MONDAY SHOULDERS 3, MONDAY ARMS 3, WEDNESDAY BACK 4, WEDNESDAY BACK 3, WEDNESDAY ARMS 3, FRIDAY LEGS 4, FRIDAY LEGS 3, FRIDAY CORE 3",
            "Upper Lower Strength | MONDAY CHEST 5, MONDAY BACK 4, TUESDAY LEGS 5, TUESDAY CORE 3, THURSDAY BACK 4, THURSDAY CHEST 3, THURSDAY SHOULDERS 3, FRIDAY LEGS 4, FRIDAY LEGS 3",
            "Fat Burn Circuit     | MONDAY CARDIO 4, MONDAY LEGS 3, WEDNESDAY CARDIO 1, WEDNESDAY CHEST 3, FRIDAY CARDIO 1, FRIDAY CORE 3",
            "Kettlebell Burn      | TUESDAY LEGS 5, TUESDAY CORE 3, THURSDAY CARDIO 4, THURSDAY CHEST 3, SATURDAY CARDIO 1, SATURDAY LEGS 3",
            "Cardio Builder       | MONDAY CARDIO 1, TUESDAY CARDIO 1, THURSDAY CARDIO 1, FRIDAY CARDIO 1, SATURDAY CARDIO 1"})
    void everyStarterRoutineIsValid(String name, String plan) {
        List<PlannedExercise> items = new ArrayList<>();
        Set<DayOfWeek> restDays = new HashSet<>(List.of(DayOfWeek.values()));
        for (String part : plan.split(", ")) {
            String[] words = part.split(" ");
            DayOfWeek day = DayOfWeek.valueOf(words[0]);
            items.add(item(exercise(part, MuscleGroup.valueOf(words[1]), Equipment.OTHER, 3.5), day, Integer.parseInt(words[2])));
            restDays.remove(day); // days that are not listed are rest days
        }
        assertEquals(new ValidationResult(List.of(), List.of()), validator.validate(restDays, items), name);
    }

    // ---------- UC3.5 CalorieCalculator ----------

    @Test
    void caloriesAreMetTimesWeightTimesHours() {
        assertEquals(79.3, calculator.calories(benchPress, 68, 20));   // 3.5 x 68 x 20 / 60 = 79.33
        assertEquals(124.7, calculator.calories(ropeJumping, 68, 10)); // 11 x 68 x 10 / 60 = 124.67
    }

    @Test
    void theSessionTotalIsTheSumOfTheRoundedValues() {
        assertEquals(204.0, calculator.total(List.of(79.3, 124.7)));
        assertEquals(0.3, calculator.total(List.of(0.1, 0.2))); // 0.1 + 0.2 is 0.30000000000000004 in Java
        assertEquals(0, calculator.total(List.of()));
    }

    // ---------- UC3.5, UC3.6 ProgressAnalyser ----------

    @Test
    void oneRepMaxIsEstimatedFromWeightAndReps() {
        assertEquals(80.0, analyser.oneRepMax(60, 10)); // 60 x (1 + 10 / 30)
        assertEquals(100.0, analyser.oneRepMax(100, 1));
    }

    @Test
    void volumeDependsOnTheExercise() {
        SessionResult session = session(1, TODAY, new EntryResult(3, 10, 60, 20), new EntryResult(2, 5, 70, 10));
        assertEquals(30, analyser.volume(ropeJumping, session));   // 20 + 10 minutes
        assertEquals(40, analyser.volume(pushUp, session));        // 30 + 10 reps
        assertEquals(2500, analyser.volume(benchPress, session));  // 1800 + 700 kg
    }

    @ParameterizedTest
    @CsvSource({
            "1500, 1600, 1800, PROGRESSING",
            "1800, 1700, 1810, PLATEAU",
            "1800, 1700, 1500, DECLINING",
            "1000, 1000, 1025, PLATEAU",       // exactly +2.5% is not above the limit
            "1000, 1000, 1026, PROGRESSING",
            "1000, 1000, 975, PLATEAU",        // exactly -2.5%
            "1000, 1000, 974, DECLINING",
            "0, 1000, 1000, NOT_ENOUGH_DATA"}) // cannot divide by 0
    void trendComparesTheNewestVolumeWithTheOldest(double first, double second, double third, Trend expected) {
        assertEquals(expected, analyser.trend(benchPress, List.of(
                volume(1, 5, first), volume(2, 3, second), volume(3, 1, third))));
    }

    @Test
    void twoSessionsAreNotEnoughForATrend() {
        assertEquals(Trend.NOT_ENOUGH_DATA, analyser.trend(benchPress, List.of(volume(1, 3, 1500), volume(2, 1, 1800))));
    }

    @Test
    void trendUsesTheLastThreeSessionsByDateThenId() {
        // Not in order. The last three are 1000 (id 2), 1200 (id 3) and 1500 (id 4, same day as id 3)
        List<SessionResult> sessions = List.of(volume(4, 1, 1500), volume(1, 9, 5000), volume(3, 1, 1200), volume(2, 5, 1000));
        assertEquals(Trend.PROGRESSING, analyser.trend(benchPress, sessions));
    }

    @Test
    void theFirstSessionIsNotARecord() {
        assertFalse(analyser.isNewRecord(benchPress, weight(10, 60), TODAY, List.of()));
    }

    @Test
    void aRecordMustBeBetterThanBefore() {
        List<SessionResult> before = List.of(session(1, TODAY.minusDays(3), weight(10, 60)));
        assertFalse(analyser.isNewRecord(benchPress, weight(10, 60), TODAY, before)); // equal
        assertFalse(analyser.isNewRecord(benchPress, weight(8, 60), TODAY, before));  // fewer reps
        assertTrue(analyser.isNewRecord(benchPress, weight(12, 60), TODAY, before));  // same weight, more reps
        assertTrue(analyser.isNewRecord(benchPress, weight(1, 65), TODAY, before));   // more weight, lower 1RM
    }

    @Test
    void cardioRecordsUseMinutesAndBodyweightRecordsUseReps() {
        List<SessionResult> before = List.of(session(1, TODAY.minusDays(3), new EntryResult(3, 10, 0, 20)));
        assertTrue(analyser.isNewRecord(ropeJumping, new EntryResult(1, 1, 0, 21), TODAY, before));
        assertFalse(analyser.isNewRecord(ropeJumping, new EntryResult(3, 50, 0, 20), TODAY, before));
        assertTrue(analyser.isNewRecord(pushUp, new EntryResult(1, 11, 0, 5), TODAY, before));
        assertFalse(analyser.isNewRecord(pushUp, new EntryResult(9, 10, 0, 60), TODAY, before)); // more sets, same reps
    }

    @Test
    void aRecordIgnoresSessionsAfterItsDate() {
        SessionResult earlier = session(1, TODAY.minusDays(9), weight(10, 50));
        SessionResult later = session(2, TODAY, weight(10, 100));
        assertTrue(analyser.isNewRecord(benchPress, weight(10, 60), TODAY.minusDays(5), List.of(earlier, later)));
        assertFalse(analyser.isNewRecord(benchPress, weight(10, 60), TODAY, List.of(earlier, later))); // same day counts
        assertFalse(analyser.isNewRecord(benchPress, weight(10, 60), TODAY.minusDays(10), List.of(earlier, later))); // now the first
    }

    @Test
    void analyseGivesTheBestResultsTheTrendAndATip() {
        List<SessionResult> sessions = List.of(session(1, TODAY.minusDays(6), weight(10, 50)),
                session(2, TODAY.minusDays(3), weight(10, 55)), session(3, TODAY, weight(10, 60)));
        assertEquals(new ExerciseProgress(60, 80.0, Trend.PROGRESSING, "Good progress. Keep the same plan."),
                analyser.analyse(benchPress, sessions));
        assertEquals(10, analyser.analyse(pushUp, sessions).best());         // reps
        assertEquals(0, analyser.analyse(pushUp, sessions).bestOneRepMax()); // no weights, no 1RM
    }

    // ---------- UC3.7 RoutineRecommender ----------

    @Test
    void aMuscleTrainedYesterdayIsSkippedButTwoDaysAgoIsAllowed() {
        List<RoutineCandidate> routines = List.of(routine(1, Difficulty.BEGINNER, item(benchPress, MONDAY, 3), item(squat, WEDNESDAY, 3)));
        Recommendation result = recommender.recommend(FitnessGoal.BUILD_MUSCLE, routines,
                Map.of(MuscleGroup.CHEST, TODAY.minusDays(1), MuscleGroup.LEGS, TODAY.minusDays(2)), TODAY);
        assertFalse(result.restDay());
        assertEquals(List.of(new RecommendedDay(1L, "Routine 1", Difficulty.BEGINNER, WEDNESDAY, 2, "LEGS rested for 2 days")),
                result.days());
    }

    @Test
    void oneTiredMuscleBlocksTheWholeDay() {
        List<RoutineCandidate> routines = List.of(routine(1, Difficulty.BEGINNER, item(benchPress, MONDAY, 3), item(squat, MONDAY, 3)));
        assertTrue(recommender.recommend(FitnessGoal.BUILD_MUSCLE, routines,
                Map.of(MuscleGroup.CHEST, TODAY.minusDays(1), MuscleGroup.LEGS, TODAY.minusDays(5)), TODAY).restDay());
    }

    @Test
    void everythingTiredMeansARestDay() {
        List<RoutineCandidate> routines = List.of(routine(1, Difficulty.BEGINNER, item(benchPress, MONDAY, 3), item(squat, WEDNESDAY, 3)));
        Recommendation result = recommender.recommend(FitnessGoal.BUILD_MUSCLE, routines,
                Map.of(MuscleGroup.CHEST, TODAY, MuscleGroup.LEGS, TODAY.minusDays(1)), TODAY);
        assertEquals(new Recommendation(true, "Your muscles are still recovering. Take a rest day.", List.of()), result);
    }

    @Test
    void aGoalWithoutRoutinesGivesAMessage() {
        List<RoutineCandidate> routines = List.of(routine(1, Difficulty.BEGINNER, item(benchPress, MONDAY, 3)));
        assertEquals(new Recommendation(false, "No routine has this goal", List.of()),
                recommender.recommend(FitnessGoal.LOSE_WEIGHT, routines, Map.of(), TODAY));
    }

    @Test
    void cardioAndNeverTrainedMusclesCountAsSevenDays() {
        List<RoutineCandidate> routines = List.of(
                routine(1, Difficulty.BEGINNER, item(ropeJumping, MONDAY, 1)), routine(2, Difficulty.BEGINNER, item(squat, MONDAY, 3)));
        List<RecommendedDay> days = recommender.recommend(FitnessGoal.BUILD_MUSCLE, routines,
                Map.of(MuscleGroup.CARDIO, TODAY), TODAY).days();
        assertEquals(List.of(7, 7), days.stream().map(RecommendedDay::daysRested).toList());
        assertEquals("CARDIO ready to train", days.get(0).reason());
    }

    @Test
    void moreThanSevenDaysOfRestCountsTheSameAsNeverTrained() {
        List<RoutineCandidate> routines = List.of(
                routine(1, Difficulty.ADVANCED, item(benchPress, MONDAY, 3)), routine(2, Difficulty.BEGINNER, item(squat, MONDAY, 3)));
        List<RecommendedDay> days = recommender.recommend(FitnessGoal.BUILD_MUSCLE, routines,
                Map.of(MuscleGroup.CHEST, TODAY.minusDays(10)), TODAY).days();
        assertEquals(List.of(2L, 1L), days.stream().map(RecommendedDay::routineId).toList()); // equal rest, so the easier one is first
        assertEquals(List.of(7, 7), days.stream().map(RecommendedDay::daysRested).toList());
        assertEquals("CHEST rested for 10 days", days.get(1).reason());
    }

    @Test
    void theReasonNamesTheLeastRestedMuscles() {
        ExerciseInfo curl = exercise("Dumbbell Curl", MuscleGroup.ARMS, Equipment.DUMBBELL, 3.5);
        List<RoutineCandidate> routines = List.of(routine(1, Difficulty.BEGINNER,
                item(benchPress, MONDAY, 3), item(curl, MONDAY, 3), item(squat, MONDAY, 3)));
        Recommendation result = recommender.recommend(FitnessGoal.BUILD_MUSCLE, routines, Map.of(MuscleGroup.CHEST, TODAY.minusDays(3),
                MuscleGroup.ARMS, TODAY.minusDays(3), MuscleGroup.LEGS, TODAY.minusDays(5)), TODAY);
        assertEquals("CHEST, ARMS rested for 3 days", result.days().get(0).reason());
    }

    @Test
    void sortsByRestThenDifficultyThenIdAndReturnsThree() {
        List<RoutineCandidate> routines = List.of(
                routine(5, Difficulty.BEGINNER, item(benchPress, MONDAY, 3)), // rested 3 days, so it comes last
                routine(4, Difficulty.ADVANCED, item(squat, MONDAY, 3)),
                routine(3, Difficulty.BEGINNER, item(squat, MONDAY, 3)),
                routine(2, Difficulty.BEGINNER, item(squat, MONDAY, 3)));
        List<RecommendedDay> days = recommender.recommend(FitnessGoal.BUILD_MUSCLE, routines,
                Map.of(MuscleGroup.CHEST, TODAY.minusDays(3), MuscleGroup.LEGS, TODAY.minusDays(5)), TODAY).days();
        assertEquals(List.of(2L, 3L, 4L), days.stream().map(RecommendedDay::routineId).toList());
    }

    // ---------- helpers ----------

    private static ExerciseInfo exercise(String name, MuscleGroup muscle, Equipment equipment, double met) {
        return new ExerciseInfo() {
            public String getName() { return name; }
            public MuscleGroup getMuscleGroup() { return muscle; }
            public Equipment getEquipment() { return equipment; }
            public double getMet() { return met; }
        };
    }

    private static PlannedExercise item(ExerciseInfo exercise, DayOfWeek day, int sets) {
        return new PlannedExercise(exercise, day, sets, 10);
    }

    private static RoutineCandidate routine(long id, Difficulty difficulty, PlannedExercise... items) {
        return new RoutineCandidate(id, "Routine " + id, FitnessGoal.BUILD_MUSCLE, difficulty, List.of(items));
    }

    private static SessionResult session(long id, LocalDate date, EntryResult... entries) {
        return new SessionResult(id, date, List.of(entries));
    }

    private static EntryResult weight(int reps, double weightKg) {
        return new EntryResult(3, reps, weightKg, 20);
    }

    // A session with exactly this volume: 1 set x 1 rep x weight
    private static SessionResult volume(long id, int daysAgo, double volume) {
        return session(id, TODAY.minusDays(daysAgo), new EntryResult(1, 1, volume, 20));
    }
}
