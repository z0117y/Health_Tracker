package com.healthtracker.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.healthtracker.api.model.workout.Routine;
import com.healthtracker.api.repository.workout.ExerciseRepository;
import com.healthtracker.api.repository.workout.RoutineRepository;
import com.healthtracker.api.service.WorkoutService;
import com.healthtracker.api.workout.logic.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Module 3 (Workout): UC3.1 to UC3.7 through the REST API.
// The exercises and starter routines come from the real seed file. It runs before every test, like at every start of the app.
@Sql("/data-workout.sql")
class WorkoutTests extends ApiTest {
    private static final String API = "/api/workout";

    @Autowired ExerciseRepository exercises;
    @Autowired RoutineRepository routines;
    @Autowired WorkoutService workoutService;

    // Every response of this module is checked: it never contains a password or its hash
    @Override
    ResultActions call(HttpMethod method, String url, String token, Object body) throws Exception {
        ResultActions result = super.call(method, url, token, body);
        if (url.startsWith(API)) {
            String text = result.andReturn().getResponse().getContentAsString();
            assertFalse(text.toLowerCase().contains("password"), text);
            assertFalse(text.contains("$2a$"), text);
        }
        return result;
    }

    // ---------- Seed file ----------

    @Test
    @Transactional // the items are loaded later than the routine
    @Sql({"/data-workout.sql", "/data-workout.sql"}) // twice, like two starts of the app
    void theSeedFileCanRunTwiceAndEveryStarterRoutineIsValid() {
        assertEquals(25, exercises.count());
        List<Routine> starters = routines.findByUserIsNullOrderById();
        assertEquals(List.of("Full Body Basics", "Push Pull Legs", "Upper Lower Strength", "Fat Burn Circuit",
                "Kettlebell Burn", "Cardio Builder"), starters.stream().map(Routine::getName).toList());
        assertEquals(List.of(9, 9, 9, 6, 6, 5), starters.stream().map(r -> r.getItems().size()).toList());

        for (Routine routine : starters) {
            Set<DayOfWeek> restDays = Arrays.stream(routine.getRestDays().split(","))
                    .map(DayOfWeek::valueOf).collect(Collectors.toSet());
            List<PlannedExercise> items = routine.getItems().stream()
                    .map(i -> new PlannedExercise(i.getExercise(), i.getTrainingDay(), i.getSets(), i.getReps())).toList();
            assertEquals(new ValidationResult(List.of(), List.of()),
                    new RoutineValidator().validate(restDays, items), routine.getName());
        }
    }

    // ---------- UC3.1 ----------

    @Test
    void exercisesCanBeSearchedAndFiltered() throws Exception {
        String token = login(newUser("search"));
        get(API + "/exercises", token).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(25));
        get(API + "/exercises?muscle=CHEST&difficulty=BEGINNER", token)
                .andExpect(jsonPath("$[*].name", contains("Machine Chest Press", "Push Up")));
        get(API + "/exercises?name=SQUAT", token)
                .andExpect(jsonPath("$[*].name", contains("Barbell Squat", "Bodyweight Squat")));
        get(API + "/exercises?equipment=KETTLEBELL", token)
                .andExpect(jsonPath("$[*].name", contains("Kettlebell Swing")));
        get(API + "/exercises?minMet=9.3&maxMet=9.8", token) // both ends are included
                .andExpect(jsonPath("$[*].name", contains("Kettlebell Swing", "Stair Climber")));
        get(API + "/exercises?name=nothing", token).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void wrongFiltersAreRefused() throws Exception {
        String token = login(newUser("filters"));
        get(API + "/exercises?minMet=9&maxMet=5", token).andExpect(status().isBadRequest())
                .andExpect(status().reason("The minimum MET cannot be higher than the maximum MET"));
        get(API + "/exercises?minMet=5&maxMet=5", token).andExpect(status().isOk());
        get(API + "/exercises?muscle=NOSE", token).andExpect(status().isBadRequest());
    }

    // ---------- UC3.2, UC3.3 ----------

    @Test
    void aGoodRoutineIsSavedUpdatedAndDeleted() throws Exception {
        String token = login(newUser("routine"));
        JsonNode saved = read(post(API + "/routines", token, routine("My plan", item("Push Up", "MONDAY", 3)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saved").value(true))
                .andExpect(jsonPath("$.routine.restDays").value("SATURDAY,SUNDAY"))
                .andExpect(jsonPath("$.routine.coachName").isEmpty())).get("routine");
        String url = API + "/routines/" + saved.get("id").asLong();

        put(url, token, routine("New plan", item("Lunge", "TUESDAY", 4), item("Crunch", "FRIDAY", 2)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.saved").value(true));
        get(API + "/routines", token).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("New plan"))
                .andExpect(jsonPath("$[0].items[*].exercise.name", contains("Lunge", "Crunch")));

        call(HttpMethod.DELETE, url, token, null).andExpect(status().isNoContent());
        get(API + "/routines", token).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void aRoutineWithErrorsIsNeverSaved() throws Exception {
        String token = login(newUser("errors"));
        Map<String, Object> body = routine("Bad plan", item("Push Up", "SUNDAY", 3));
        body.put("confirmed", true); // confirming does not help
        post(API + "/routines", token, body).andExpect(status().isOk())
                .andExpect(jsonPath("$.saved").value(false))
                .andExpect(jsonPath("$.errors", contains("SUNDAY is a rest day, but it has Push Up")))
                .andExpect(jsonPath("$.routine").isEmpty());
        body = routine("No rest", item("Push Up", "MONDAY", 3));
        body.remove("restDays");
        post(API + "/routines", token, body).andExpect(jsonPath("$.saved").value(false))
                .andExpect(jsonPath("$.errors", contains("Choose at least one rest day")));
        get(API + "/routines", token).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void twentySetsAWeekAreSavedButTwentyOneAreNot() throws Exception {
        String token = login(newUser("volume"));
        post(API + "/routines", token, routine("20", item("Push Up", "MONDAY", 10), item("Bench Press", "THURSDAY", 10)))
                .andExpect(jsonPath("$.saved").value(true));
        post(API + "/routines", token, routine("21", item("Push Up", "MONDAY", 10), item("Bench Press", "THURSDAY", 11)))
                .andExpect(jsonPath("$.saved").value(false))
                .andExpect(jsonPath("$.errors", contains("CHEST has 21 sets a week. The limit is 20")));
    }

    @Test
    void warningsMustBeConfirmed() throws Exception {
        String token = login(newUser("warnings"));
        Map<String, Object> body = routine("Legs", item("Lunge", "MONDAY", 3), item("Leg Press", "TUESDAY", 3));
        String warning = "LEGS is trained on MONDAY and TUESDAY. Rest it for a day in between";
        post(API + "/routines", token, body).andExpect(status().isOk())
                .andExpect(jsonPath("$.saved").value(false)).andExpect(jsonPath("$.warnings", contains(warning)));
        get(API + "/routines", token).andExpect(jsonPath("$.length()").value(0));

        body.put("confirmed", true);
        post(API + "/routines", token, body)
                .andExpect(jsonPath("$.saved").value(true)).andExpect(jsonPath("$.warnings", contains(warning)));
        get(API + "/routines", token).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void anUpdateWithProblemsKeepsTheOldRoutine() throws Exception {
        String token = login(newUser("keep"));
        long id = saveRoutine(token, routine("Old", item("Push Up", "MONDAY", 3)));
        put(API + "/routines/" + id, token, routine("New", item("Push Up", "SUNDAY", 3)))
                .andExpect(jsonPath("$.saved").value(false));
        get(API + "/routines", token).andExpect(jsonPath("$[0].name").value("Old"))
                .andExpect(jsonPath("$[0].items[0].trainingDay").value("MONDAY"));
    }

    @Test
    void theLimitsOfARoutineAreChecked() throws Exception {
        String token = login(newUser("routinelimits"));
        for (int sets : new int[]{1, 20}) {
            post(API + "/routines", token, routine("Sets", item("Push Up", "MONDAY", sets)))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.saved").value(true));
        }
        for (int sets : new int[]{0, 21}) {
            refused(post(API + "/routines", token, routine("Sets", item("Push Up", "MONDAY", sets))),
                    "Sets must be between 1 and 20");
        }
        for (int reps : new int[]{1, 100}) {
            post(API + "/routines", token, routine("Reps", with(item("Push Up", "MONDAY", 3), "reps", reps)))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.saved").value(true));
        }
        for (int reps : new int[]{0, 101}) {
            refused(post(API + "/routines", token, routine("Reps", with(item("Push Up", "MONDAY", 3), "reps", reps))),
                    "Reps must be between 1 and 100");
        }
        refused(post(API + "/routines", token, routine("Empty")), "Add at least one exercise");
        refused(post(API + "/routines", token, routine(" ", item("Push Up", "MONDAY", 3))), "Name is required");
        post(API + "/routines", token, routine("n".repeat(100), item("Push Up", "MONDAY", 3)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.saved").value(true));
        refused(post(API + "/routines", token, routine("n".repeat(101), item("Push Up", "MONDAY", 3))),
                "Name must be at most 100 characters");
        refused(post(API + "/routines", token, with(routine("No goal", item("Push Up", "MONDAY", 3)), "goal", null)),
                "Goal and difficulty are required");
        refused(post(API + "/routines", token, routine("No day", with(item("Push Up", "MONDAY", 3), "trainingDay", null))),
                "exerciseId and trainingDay are required");
        post(API + "/routines", token, routine("Unknown", with(item("Push Up", "MONDAY", 3), "exerciseId", -1)))
                .andExpect(status().isNotFound()).andExpect(status().reason("Exercise not found"));
    }

    @Test
    void someoneElsesRoutineAndStarterRoutinesAreNotFound() throws Exception {
        String owner = login(newUser("owner"));
        String thief = login(newUser("thief"));
        long mine = saveRoutine(owner, routine("Mine", item("Push Up", "MONDAY", 3)));
        long starter = routines.findByUserIsNullOrderById().get(0).getId();
        for (long id : new long[]{mine, starter, -1}) {
            put(API + "/routines/" + id, thief, routine("Stolen", item("Push Up", "MONDAY", 3)))
                    .andExpect(status().isNotFound()).andExpect(status().reason("Routine not found"));
            call(HttpMethod.DELETE, API + "/routines/" + id, thief, null).andExpect(status().isNotFound());
        }
        get(API + "/routines", owner).andExpect(jsonPath("$[0].name").value("Mine"));
        get(API + "/routines", thief).andExpect(jsonPath("$.length()").value(0));
        get(API + "/routines/starter", thief).andExpect(jsonPath("$.length()").value(6));
    }

    // ---------- UC3.4 ----------

    @Test
    void aCoachCanOnlyAssignARoutineToTheirOwnMember() throws Exception {
        String member = newUser("assigned");
        String coach = newCoach();
        String coachToken = login(coach);
        String memberToken = login(member);
        long id = saveRoutine(coachToken, routine("Coach plan", item("Push Up", "MONDAY", 3), item("Lunge", "TUESDAY", 3)));
        String url = API + "/routines/" + id + "/assign";
        Map<String, Object> body = Map.of("memberId", id(member));

        post(url, coachToken, body).andExpect(status().isForbidden())
                .andExpect(status().reason("This member is not assigned to you"));
        assign(member, coach);
        post(url, coachToken, body).andExpect(status().isOk());
        post(url, coachToken, body).andExpect(status().isConflict())
                .andExpect(status().reason("This member already has this routine"));

        // The member sees a copy with the name of the coach, but cannot edit it
        JsonNode copy = read(get(API + "/routines", memberToken).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].coachName").value("Test User"))
                .andExpect(jsonPath("$[0].sourceRoutineId").value(id))
                .andExpect(jsonPath("$[0].user").doesNotExist()).andExpect(jsonPath("$[0].assignedBy").doesNotExist())
                .andExpect(jsonPath("$[0].items[*].exercise.name", contains("Push Up", "Lunge")))).get(0);
        put(API + "/routines/" + copy.get("id").asLong(), memberToken, routine("Mine now", item("Push Up", "MONDAY", 3)))
                .andExpect(status().isForbidden()).andExpect(status().reason("This routine was assigned by your coach"));

        // The coach's own routine is separate from the copy
        call(HttpMethod.DELETE, API + "/routines/" + id, coachToken, null).andExpect(status().isNoContent());
        get(API + "/routines", memberToken).andExpect(jsonPath("$.length()").value(1));
        call(HttpMethod.DELETE, API + "/routines/" + copy.get("id").asLong(), memberToken, null)
                .andExpect(status().isNoContent());
    }

    @Test
    void assignIsForCoachesAndTheirOwnRoutines() throws Exception {
        String member = newUser("noassign");
        String coach = newCoach();
        assign(member, coach);
        String memberToken = login(member);
        String coachToken = login(coach);
        Map<String, Object> body = Map.of("memberId", id(member));

        long memberRoutine = saveRoutine(memberToken, routine("Member plan", item("Push Up", "MONDAY", 3)));
        post(API + "/routines/" + memberRoutine + "/assign", memberToken, body).andExpect(status().isForbidden())
                .andExpect(status().reason("Only a coach can assign a routine"));
        post(API + "/routines/" + memberRoutine + "/assign", adminToken(), body).andExpect(status().isForbidden());
        post(API + "/routines/" + memberRoutine + "/assign", coachToken, body).andExpect(status().isNotFound());

        long coachRoutine = saveRoutine(coachToken, routine("Coach plan", item("Push Up", "MONDAY", 3)));
        refused(post(API + "/routines/" + coachRoutine + "/assign", coachToken, Map.of()), "memberId is required");
        post(API + "/routines/" + coachRoutine + "/assign", coachToken, Map.of("memberId", -1))
                .andExpect(status().isForbidden());
    }

    // ---------- UC3.5 ----------

    @Test
    void aSessionGetsCaloriesAndRecords() throws Exception {
        String token = login(newUser("session"));
        log(token, 2, entry("Bench Press", 60)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCalories").value(79.3)) // 3.5 x 68 x 20 / 60
                .andExpect(jsonPath("$.entries[0].calories").value(79.3))
                .andExpect(jsonPath("$.entries[0].newRecord").value(false)); // the first session is the starting point
        log(token, 1, entry("Bench Press", 65)).andExpect(jsonPath("$.entries[0].newRecord").value(true));
        log(token, 0, entry("Bench Press", 65), with(entry("Rope Jumping", 0), "minutes", 10))
                .andExpect(jsonPath("$.entries[0].newRecord").value(false)) // equal is not a record
                .andExpect(jsonPath("$.entries[1].calories").value(124.7))
                .andExpect(jsonPath("$.totalCalories").value(204.0));
        get(API + "/sessions", token).andExpect(jsonPath("$.length()").value(3)) // newest first
                .andExpect(jsonPath("$[*].sessionDate", contains(daysAgo(0), daysAgo(1), daysAgo(2))));
    }

    @Test
    void theBodyWeightComesFromTheProfileWhenItIsNotTyped() throws Exception {
        String token = login(newUser("bodyweight"));
        Map<String, Object> body = session(0, entry("Bench Press", 60));
        body.remove("bodyWeightKg");
        String reason = "Enter your body weight, or fill in your biometric profile first";
        refused(post(API + "/sessions", token, body), reason); // no profile

        put("/api/profile/biometrics", token, Map.of("heightCm", 175, "weightKg", 68, "birthDate", "2000-01-01",
                "gender", "MALE", "activityLevel", "MODERATE")).andExpect(status().isOk());
        post(API + "/sessions", token, body).andExpect(status().isOk())
                .andExpect(jsonPath("$.bodyWeightKg").value(68.0)).andExpect(jsonPath("$.totalCalories").value(79.3));

        // A profile without measurements has no weight
        long measurement = read(get("/api/profile/measurements", token)).at("/measurements/0/id").asLong();
        call(HttpMethod.DELETE, "/api/profile/measurements/" + measurement, token, null).andExpect(status().isOk());
        refused(post(API + "/sessions", token, body), reason);
    }

    @Test
    void theLimitsOfASessionAreChecked() throws Exception {
        String token = login(newUser("sessionlimits"));
        checkEntryLimit(token, "sets", List.of(1, 20), List.of(0, 21), "Sets must be between 1 and 20");
        checkEntryLimit(token, "reps", List.of(1, 100), List.of(0, 101), "Reps must be between 1 and 100");
        checkEntryLimit(token, "weightKg", List.of(0, 500), List.of(-0.1, 500.1), "Weight must be between 0 and 500 kg");
        checkEntryLimit(token, "minutes", List.of(1, 300), List.of(0, 301), "Minutes must be between 1 and 300");

        for (double weight : new double[]{30, 300}) {
            post(API + "/sessions", token, with(session(0, entry("Bench Press", 60)), "bodyWeightKg", weight))
                    .andExpect(status().isOk());
        }
        for (double weight : new double[]{29.9, 300.1}) {
            refused(post(API + "/sessions", token, with(session(0, entry("Bench Press", 60)), "bodyWeightKg", weight)),
                    "Body weight must be between 30 and 300 kg");
        }

        log(token, 0, entry("Bench Press", 60)).andExpect(status().isOk());
        refused(log(token, -1, entry("Bench Press", 60)), "The date cannot be in the future");
        refused(log(token, 0), "Add at least one exercise");
        refused(log(token, 0, with(entry("Bench Press", 60), "exerciseId", null)), "exerciseId is required");
        log(token, 0, with(entry("Bench Press", 60), "exerciseId", -1)).andExpect(status().isNotFound());

        post(API + "/sessions", token, with(session(0, entry("Bench Press", 60)), "routineName", "n".repeat(100)))
                .andExpect(status().isOk());
        refused(post(API + "/sessions", token, with(session(0, entry("Bench Press", 60)), "routineName", "n".repeat(101))),
                "Name must be at most 100 characters");
    }

    @Test
    void onlyTheOwnerCanSeeAndDeleteASession() throws Exception {
        String owner = login(newUser("sessionowner"));
        String thief = login(newUser("sessionthief"));
        String url = API + "/sessions/" + read(log(owner, 0, entry("Bench Press", 60))).get("id").asLong();
        get(API + "/sessions", thief).andExpect(jsonPath("$.length()").value(0));
        call(HttpMethod.DELETE, url, thief, null).andExpect(status().isNotFound())
                .andExpect(status().reason("Session not found"));
        call(HttpMethod.DELETE, url, owner, null).andExpect(status().isNoContent());
        get(API + "/sessions", owner).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void deletingARoutineKeepsItsNameInTheHistory() throws Exception {
        String token = login(newUser("history"));
        long id = saveRoutine(token, routine("Old plan", item("Bench Press", "MONDAY", 3)));
        post(API + "/sessions", token, with(session(0, entry("Bench Press", 60)), "routineName", "Old plan"))
                .andExpect(status().isOk());
        call(HttpMethod.DELETE, API + "/routines/" + id, token, null).andExpect(status().isNoContent());
        get(API + "/sessions", token).andExpect(jsonPath("$[0].routineName").value("Old plan"));
    }

    @Test
    void caloriesBurnedAddsUpTheSessionsOfOneDay() throws Exception {
        String member = newUser("burned");
        String token = login(member);
        log(token, 0, entry("Bench Press", 60));
        log(token, 0, with(entry("Rope Jumping", 0), "minutes", 10));
        log(token, 1, entry("Bench Press", 60));
        assertEquals(204.0, workoutService.caloriesBurned(id(member), LocalDate.now())); // 79.3 + 124.7
        assertEquals(0, workoutService.caloriesBurned(id(member), LocalDate.now().minusDays(5)));
    }

    // ---------- UC3.6 ----------

    @Test
    void progressShowsTheBestResultsAndTheTrend() throws Exception {
        String token = login(newUser("progress"));
        String url = API + "/progress/" + exerciseId("Bench Press");
        get(url, token).andExpect(status().isOk()).andExpect(jsonPath("$.progress.trend").value("NOT_ENOUGH_DATA"))
                .andExpect(jsonPath("$.history.length()").value(0));
        log(token, 6, entry("Bench Press", 50));
        log(token, 4, entry("Bench Press", 55));
        get(url, token).andExpect(jsonPath("$.progress.trend").value("NOT_ENOUGH_DATA"));

        long last = read(log(token, 2, entry("Bench Press", 60), entry("Push Up", 0))).get("id").asLong();
        get(url, token).andExpect(jsonPath("$.progress.best").value(60.0))
                .andExpect(jsonPath("$.progress.bestOneRepMax").value(80.0))
                .andExpect(jsonPath("$.progress.trend").value("PROGRESSING"))
                .andExpect(jsonPath("$.progress.tip").value("Good progress. Keep the same plan."))
                .andExpect(jsonPath("$.history[*].volume", contains(1500.0, 1650.0, 1800.0))); // oldest first
        get(API + "/progress", token).andExpect(jsonPath("$[*].name", contains("Bench Press", "Push Up")));

        // Worked out again after a session is deleted
        call(HttpMethod.DELETE, API + "/sessions/" + last, token, null).andExpect(status().isNoContent());
        get(url, token).andExpect(jsonPath("$.progress.best").value(55.0))
                .andExpect(jsonPath("$.progress.trend").value("NOT_ENOUGH_DATA"));
        get(API + "/progress", token).andExpect(jsonPath("$[*].name", contains("Bench Press")));
        get(API + "/progress/-1", token).andExpect(status().isNotFound());
    }

    @Test
    void onlyTheAssignedCoachAndAnAdminSeeAMembersProgress() throws Exception {
        String member = newUser("watched");
        String coach = newCoach();
        log(login(member), 0, entry("Bench Press", 60)).andExpect(status().isOk());
        String list = API + "/members/" + id(member) + "/progress";
        String details = list + "/" + exerciseId("Bench Press");
        String coachToken = login(coach);
        String other = login(newUser("nosy"));

        for (String url : List.of(list, details)) {
            get(url, coachToken).andExpect(status().isForbidden())
                    .andExpect(status().reason("This member is not assigned to you"));
            get(url, other).andExpect(status().isForbidden());
        }
        assign(member, coach);
        get(list, coachToken).andExpect(status().isOk()).andExpect(jsonPath("$[*].name", contains("Bench Press")));
        get(details, coachToken).andExpect(status().isOk()).andExpect(jsonPath("$.progress.best").value(60.0));
        get(details, other).andExpect(status().isForbidden());
        get(details, login(newCoach())).andExpect(status().isForbidden()); // a different coach

        get(details, adminToken()).andExpect(status().isOk());
        get(API + "/members/-1/progress", adminToken()).andExpect(status().isNotFound());
        get(API + "/members/-1/progress", coachToken).andExpect(status().isForbidden());
    }

    // ---------- UC3.7 ----------

    @Test
    void aTiredMuscleIsNotRecommended() throws Exception {
        String token = login(newUser("recommend"));
        log(token, 1, entry("Bench Press", 60)).andExpect(status().isOk());
        JsonNode result = read(get(API + "/recommendations?goal=BUILD_MUSCLE", token).andExpect(status().isOk())
                .andExpect(jsonPath("$.restDay").value(false))
                .andExpect(jsonPath("$.days[*].routineName", contains("Push Pull Legs", "Upper Lower Strength"))));
        JsonNode starters = read(get(API + "/routines/starter", token));
        for (JsonNode day : result.get("days")) {
            for (JsonNode routine : starters) {
                for (JsonNode item : routine.get("items")) {
                    if (routine.get("id").equals(day.get("routineId")) && item.get("trainingDay").equals(day.get("day"))) {
                        assertNotEquals("CHEST", item.at("/exercise/muscleGroup").asText());
                    }
                }
            }
        }
    }

    @Test
    void everythingTiredMeansARestDay() throws Exception {
        String token = login(newUser("tired"));
        log(token, 1, entry("Bench Press", 60), entry("Barbell Row", 50), entry("Leg Press", 80),
                entry("Shoulder Press", 10), entry("Crunch", 0)).andExpect(status().isOk());
        get(API + "/recommendations?goal=STAY_FIT", token).andExpect(status().isOk())
                .andExpect(jsonPath("$.restDay").value(true)).andExpect(jsonPath("$.days.length()").value(0))
                .andExpect(jsonPath("$.message").value("Your muscles are still recovering. Take a rest day."));
    }

    @Test
    void ownRoutinesAreRecommendedToo() throws Exception {
        String token = login(newUser("ownroutine"));
        long id = saveRoutine(token, with(routine("My cardio", item("Burpee", "MONDAY", 3)), "goal", "IMPROVE_ENDURANCE"));
        get(API + "/recommendations?goal=IMPROVE_ENDURANCE", token)
                .andExpect(jsonPath("$.days[*].routineName", contains("Cardio Builder", "My cardio")))
                .andExpect(jsonPath("$.days[1].routineId").value(id));
        get(API + "/recommendations?goal=IMPROVE_ENDURANCE", login(newUser("someoneelse")))
                .andExpect(jsonPath("$.days[*].routineName", contains("Cardio Builder")));
        get(API + "/recommendations", token).andExpect(status().isBadRequest());
        get(API + "/recommendations?goal=NOTHING", token).andExpect(status().isBadRequest());
    }

    // ---------- Access ----------

    @Test
    void sessionsAndRecommendationsAreForMembersOnly() throws Exception {
        for (String token : List.of(login(newCoach()), adminToken())) {
            log(token, 0, entry("Bench Press", 60)).andExpect(status().isForbidden())
                    .andExpect(status().reason("Only a member can log a workout"));
            get(API + "/recommendations?goal=STAY_FIT", token).andExpect(status().isForbidden())
                    .andExpect(status().reason("Only a member can get a recommendation"));
        }
    }

    @Test
    void everythingNeedsALogin() throws Exception {
        for (String path : List.of("/exercises", "/routines", "/routines/starter", "/sessions", "/progress", "/progress/1",
                "/members/1/progress", "/members/1/progress/1", "/recommendations?goal=STAY_FIT")) {
            get(API + path, null).andExpect(status().isUnauthorized());
        }
        post(API + "/routines", null, routine("No login", item("Push Up", "MONDAY", 3))).andExpect(status().isUnauthorized());
        log(null, 0, entry("Bench Press", 60)).andExpect(status().isUnauthorized());
    }

    // ---------- helpers ----------

    private long exerciseId(String name) {
        return exercises.findAll().stream().filter(e -> e.getName().equals(name)).findFirst().orElseThrow().getId();
    }

    // Goal BUILD_MUSCLE, rest on SATURDAY and SUNDAY, not confirmed
    @SafeVarargs
    private Map<String, Object> routine(String name, Map<String, Object>... items) {
        return new HashMap<>(Map.of("name", name, "goal", "BUILD_MUSCLE", "difficulty", "BEGINNER",
                "restDays", List.of("SUNDAY", "SATURDAY"), "items", List.of(items), "confirmed", false));
    }

    private Map<String, Object> item(String exercise, String day, int sets) {
        return new HashMap<>(Map.of("exerciseId", exerciseId(exercise), "trainingDay", day, "sets", sets, "reps", 10));
    }

    private long saveRoutine(String token, Map<String, Object> body) throws Exception {
        return read(post(API + "/routines", token, with(body, "confirmed", true)).andExpect(status().isOk())
                .andExpect(jsonPath("$.saved").value(true))).at("/routine/id").asLong();
    }

    // 3 sets of 10 in 20 minutes
    private Map<String, Object> entry(String exercise, double weightKg) {
        return new HashMap<>(Map.of("exerciseId", exerciseId(exercise), "sets", 3, "reps", 10,
                "weightKg", weightKg, "minutes", 20));
    }

    // Body weight 68 kg
    @SafeVarargs
    private Map<String, Object> session(int daysAgo, Map<String, Object>... entries) {
        return new HashMap<>(Map.of("sessionDate", daysAgo(daysAgo), "bodyWeightKg", 68, "entries", List.of(entries)));
    }

    @SafeVarargs
    private ResultActions log(String token, int daysAgo, Map<String, Object>... entries) throws Exception {
        return post(API + "/sessions", token, session(daysAgo, entries));
    }

    private String daysAgo(int days) {
        return LocalDate.now().minusDays(days).toString();
    }

    private Map<String, Object> with(Map<String, Object> body, String field, Object value) {
        body.put(field, value);
        return body;
    }

    private void checkEntryLimit(String token, String field, List<Number> inside, List<Number> outside, String reason)
            throws Exception {
        for (Number value : inside) {
            log(token, 0, with(entry("Bench Press", 60), field, value)).andExpect(status().isOk());
        }
        for (Number value : outside) {
            refused(log(token, 0, with(entry("Bench Press", 60), field, value)), reason);
        }
    }

    private void refused(ResultActions result, String reason) throws Exception {
        result.andExpect(status().isBadRequest()).andExpect(status().reason(reason));
    }
}
