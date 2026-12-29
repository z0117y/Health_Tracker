package com.healthtracker.osgi.workout.shell;

import com.healthtracker.osgi.workout.api.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

// Gogo commands for Module 3. Each public method is one command, e.g. "workout:sessions".
public class WorkoutCommands {

    static final String[] FUNCTIONS = {"usage", "exercises", "filter", "newroutine", "add", "save", "confirm",
            "routines", "delroutine", "assign", "entry", "log", "sessions", "delsession",
            "progress", "memberprogress", "recommend"};

    // A routine that is being typed. warned = true after workout:save showed only warnings.
    private static class RoutineDraft {
        long userId;
        String name;
        FitnessGoal goal;
        Difficulty difficulty;
        Set<DayOfWeek> restDays;
        final List<RoutineItemRequest> items = new ArrayList<>();
        boolean warned;
    }

    private final Supplier<WorkoutService> tracker;   // gives null when workout-impl is stopped
    private RoutineDraft routineDraft;
    private long entriesUserId;                       // who typed the entries below
    private final List<SessionEntryRequest> entries = new ArrayList<>();

    WorkoutCommands(Supplier<WorkoutService> tracker) {
        this.tracker = tracker;
    }

    public String usage() {
        return String.join("\n",
            "Module 3 Workout commands (log in first with ht:login)",
            "  workout:exercises [name]                                      UC3.1 list or search exercises",
            "  workout:filter <muscle|-> <difficulty|-> <equipment|-> <minMet>   UC3.1 filter exercises",
            "  workout:newroutine <name> <goal> <difficulty> <restDays>      UC3.2 start a routine",
            "  workout:add <day> <exerciseId> <sets> <reps>                  UC3.2 add an exercise to it",
            "  workout:save                                                  UC3.3 check and save it",
            "  workout:confirm                                               save it although there are warnings",
            "  workout:routines                                              UC3.2 my routines and starter routines",
            "  workout:delroutine <routineId>                                delete one of my routines",
            "  workout:assign <routineId> <memberId>                         UC3.4 give a copy to my member (COACH)",
            "  workout:entry <exerciseId> <sets> <reps> <kg> <minutes>       UC3.5 add an exercise to a session",
            "  workout:log <date|today> [bodyWeight]                         UC3.5 save the session",
            "  workout:sessions                                              my sessions, newest first",
            "  workout:delsession <sessionId>                                delete one of my sessions",
            "  workout:progress [exerciseId]                                 UC3.6 my records and trend",
            "  workout:memberprogress <memberId> [exerciseId]                UC3.6 a member (their COACH or ADMIN)",
            "  workout:recommend <goal>                                      UC3.7 what to train today",
            "Muscles: " + names(MuscleGroup.class) + ". Difficulty: " + names(Difficulty.class),
            "Equipment: " + names(Equipment.class) + ". Goals: " + names(FitnessGoal.class),
            "Rest days look like SATURDAY,SUNDAY. Dates look like 2027-01-04. For cardio use 1 set, 1 rep and 0 kg.");
    }

    // ---------- UC3.1 ----------

    public String exercises() {
        return exercises("");
    }

    public String exercises(String name) {
        return run(() -> table(service().getExercises(name, null, null, null, null, null)));
    }

    public String filter(String muscle, String difficulty, String equipment, double minMet) {
        return run(() -> table(service().getExercises(null, orNull(MuscleGroup.class, muscle),
                orNull(Difficulty.class, difficulty), orNull(Equipment.class, equipment), minMet, null)));
    }

    // ---------- UC3.2 and UC3.3 ----------

    public String newroutine(String name, String goal, String difficulty, String restDays) {
        return run(() -> {
            RoutineDraft draft = new RoutineDraft();
            draft.userId = service().currentUserId();
            draft.name = name;
            draft.goal = parse(FitnessGoal.class, goal);
            draft.difficulty = parse(Difficulty.class, difficulty);
            draft.restDays = EnumSet.noneOf(DayOfWeek.class);
            if (!restDays.equals("-")) {
                for (String day : restDays.split(",")) {
                    draft.restDays.add(parse(DayOfWeek.class, day));
                }
            }
            routineDraft = draft;
            return "Started routine " + name + ". Add exercises with workout:add, then type workout:save.";
        });
    }

    public String add(String day, long exerciseId, int sets, int reps) {
        return run(() -> {
            RoutineDraft draft = myRoutineDraft();
            RoutineItemRequest item = new RoutineItemRequest(exerciseId, parse(DayOfWeek.class, day), sets, reps);
            Exercise exercise = service().checkItem(item);
            draft.items.add(item);
            draft.warned = false;   // the warnings were about the routine before this change
            return "Added " + exercise.name() + " " + sets + " x " + reps + " on " + item.day()
                    + " (" + draft.items.size() + " in this routine)";
        });
    }

    public String save() {
        return run(() -> saveRoutine(false));
    }

    public String confirm() {
        return run(() -> myRoutineDraft().warned ? saveRoutine(true) : "Nothing to confirm. Type workout:save first.");
    }

    private String saveRoutine(boolean confirmed) {
        RoutineDraft draft = myRoutineDraft();
        RoutineResult result = service().createRoutine(new RoutineRequest(draft.name, draft.goal, draft.difficulty,
                draft.restDays, draft.items), confirmed);
        if (result.saved()) {
            routineDraft = null;
            return "Saved routine\n" + text(result.routine());
        }
        String warnings = result.warnings().isEmpty() ? "" : "\nWARNING\n  " + String.join("\n  ", result.warnings());
        if (!result.errors().isEmpty()) {
            draft.warned = false;   // errors cannot be confirmed
            return "ERROR\n  " + String.join("\n  ", result.errors()) + warnings
                    + "\nNot saved. Start again with workout:newroutine.";
        }
        draft.warned = true;
        return warnings.trim() + "\nNot saved. Type workout:confirm to save it anyway.";
    }

    public String routines() {
        return run(() -> {
            List<Routine> mine = service().getMyRoutines();
            return "My routines\n" + (mine.isEmpty() ? "  (none)" : texts(mine))
                    + "\nStarter routines\n" + texts(service().getStarterRoutines());
        });
    }

    public String delroutine(long routineId) {
        return run(() -> {
            service().deleteRoutine(routineId);
            return "Deleted routine " + routineId;
        });
    }

    // ---------- UC3.4 ----------

    public String assign(long routineId, long memberId) {
        return run(() -> {
            Routine copy = service().assignRoutine(routineId, memberId);
            return "Assigned " + copy.name() + " to member " + memberId + " (their copy is routine " + copy.id() + ")";
        });
    }

    // ---------- UC3.5 ----------

    public String entry(long exerciseId, int sets, int reps, double weightKg, int minutes) {
        return run(() -> {
            dropEntriesOfAnotherUser();
            SessionEntryRequest entry = new SessionEntryRequest(exerciseId, sets, reps, weightKg, minutes);
            Exercise exercise = service().checkEntry(entry);
            entries.add(entry);
            return "Added " + exercise.name() + " (" + entries.size() + " in this session). Save with workout:log today.";
        });
    }

    public String log(String date) {
        return run(() -> logSession(date, null));
    }

    public String log(String date, double bodyWeightKg) {
        return run(() -> logSession(date, bodyWeightKg));
    }

    private String logSession(String date, Double bodyWeightKg) {
        dropEntriesOfAnotherUser();
        try {
            LocalDate day = date.equalsIgnoreCase("today") ? LocalDate.now() : LocalDate.parse(date);
            WorkoutSession session = service().logSession(day, bodyWeightKg, List.copyOf(entries));
            entries.clear();
            return "Saved session\n" + text(session);
        } catch (IllegalArgumentException e) {
            if (entries.isEmpty()) {
                throw e;
            }
            // e.g. no body weight in the profile, or profile-impl is stopped
            throw new IllegalArgumentException(e.getMessage()
                    + "\nYour " + entries.size() + " typed exercise(s) are kept. Try again, e.g. with a body weight: workout:log today 68");
        }
    }

    public String sessions() {
        return run(() -> {
            List<WorkoutSession> list = service().getMySessions();
            return list.isEmpty() ? "No sessions yet" : list.stream().map(this::text).collect(Collectors.joining("\n"));
        });
    }

    public String delsession(long sessionId) {
        return run(() -> {
            service().deleteSession(sessionId);
            return "Deleted session " + sessionId;
        });
    }

    // ---------- UC3.6 ----------

    public String progress() {
        return run(() -> logged(service().getMyLoggedExercises()));
    }

    public String progress(long exerciseId) {
        return run(() -> text(service().getMyProgress(exerciseId)));
    }

    public String memberprogress(long memberId) {
        return run(() -> logged(service().getMemberLoggedExercises(memberId)));
    }

    public String memberprogress(long memberId, long exerciseId) {
        return run(() -> text(service().getMemberProgress(memberId, exerciseId)));
    }

    // ---------- UC3.7 ----------

    public String recommend(String goal) {
        return run(() -> {
            Recommendation r = service().recommend(parse(FitnessGoal.class, goal));
            if (r.days().isEmpty()) {
                return r.message();
            }
            return r.days().stream().map(d -> "  [" + d.routineId() + "] " + d.routineName() + " (" + d.difficulty() + "), "
                    + d.day() + " workout: " + d.reason()).collect(Collectors.joining("\n", "Train today:\n", ""));
        });
    }

    // ---------- drafts ----------

    // A draft belongs to the user who started it. It is dropped when another user is logged in.
    private RoutineDraft myRoutineDraft() {
        if (routineDraft != null && routineDraft.userId != service().currentUserId()) {
            routineDraft = null;
        }
        if (routineDraft == null) {
            service().currentUserId();   // asks for a login first
            throw new IllegalStateException("Start a routine first with workout:newroutine");
        }
        return routineDraft;
    }

    private void dropEntriesOfAnotherUser() {
        long me = service().currentUserId();
        if (entriesUserId != me) {
            entries.clear();
            entriesUserId = me;
        }
    }

    // ---------- text ----------

    private String table(List<Exercise> list) {
        if (list.isEmpty()) {
            return "No exercise found";
        }
        StringBuilder out = new StringBuilder(String.format("%-4s %-20s %-10s %-13s %-11s %s",
                "ID", "Exercise", "Muscle", "Difficulty", "Equipment", "MET"));
        for (Exercise e : list) {
            out.append(String.format("%n%-4d %-20s %-10s %-13s %-11s %s", e.id(), e.name(), e.muscleGroup(),
                    e.difficulty(), e.equipment(), e.met()));
        }
        return out.toString();
    }

    private String logged(List<Exercise> list) {
        return list.isEmpty() ? "No workouts logged yet" : table(list);
    }

    private String texts(List<Routine> list) {
        return list.stream().map(this::text).collect(Collectors.joining("\n"));
    }

    private String text(Routine r) {
        StringBuilder out = new StringBuilder("  [" + r.id() + "] " + r.name() + ", " + r.goal() + ", " + r.difficulty()
                + (r.coachName() == null ? "" : ", assigned by coach " + r.coachName()));
        for (DayOfWeek day : DayOfWeek.values()) {
            String items = r.items().stream().filter(i -> i.day() == day)
                    .map(i -> i.exercise().name() + " " + i.sets() + "x" + i.reps()).collect(Collectors.joining(", "));
            if (!items.isEmpty()) {
                out.append("\n      ").append(day).append(": ").append(items);
            }
        }
        return out.toString();
    }

    private String text(WorkoutSession s) {
        StringBuilder out = new StringBuilder("  [" + s.id() + "] " + s.date() + ", " + s.totalCalories()
                + " kcal at " + s.bodyWeightKg() + " kg body weight");
        for (SessionEntry e : s.entries()) {
            out.append("\n      ").append(e.exercise().name()).append(": ");
            if (!unit(e.exercise()).equals("minutes")) {
                out.append(e.sets()).append(" x ").append(e.reps());
                out.append(unit(e.exercise()).equals("kg") ? " x " + e.weightKg() + " kg, " : ", ");
            }
            out.append(e.minutes()).append(" min, ").append(e.calories()).append(" kcal");
            out.append(e.newRecord() ? "  NEW RECORD" : "");
        }
        return out.toString();
    }

    private String text(ProgressResponse p) {
        String unit = unit(p.exercise());
        if (p.history().isEmpty()) {
            return p.exercise().name() + ": no sessions yet";
        }
        String out = p.exercise().name() + "\n  Best: " + p.progress().best() + " " + unit;
        if (unit.equals("kg")) {
            out += ", estimated 1RM " + p.progress().bestOneRepMax() + " kg";
        }
        out += "\n  Trend: " + p.progress().trend()
                + (p.progress().tip().isEmpty() ? " (needs 3 sessions)" : ". " + p.progress().tip());
        for (ProgressPoint point : p.history()) {
            out += "\n  " + point.date() + "  volume " + point.volume();
        }
        return out;
    }

    // What an exercise is measured in, same rule as ProgressAnalyser
    private String unit(Exercise e) {
        if (e.muscleGroup() == MuscleGroup.CARDIO) {
            return "minutes";
        }
        return e.equipment() == Equipment.BODYWEIGHT ? "reps" : "kg";
    }

    // ---------- helpers ----------

    private static <E extends Enum<E>> String names(Class<E> type) {
        return Arrays.stream(type.getEnumConstants()).map(Enum::name).collect(Collectors.joining(" "));
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String text) {
        try {
            return Enum.valueOf(type, text.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown value " + text + ". Use one of: " + names(type));
        }
    }

    // "-" means no filter
    private static <E extends Enum<E>> E orNull(Class<E> type, String text) {
        return text.equals("-") ? null : parse(type, text);
    }

    private WorkoutService service() {
        WorkoutService s = tracker.get();
        if (s == null) {
            throw new IllegalStateException("WorkoutService is not available. Is workout-impl started?");
        }
        return s;
    }

    // Shows a short error instead of a long stack trace
    private String run(Supplier<String> action) {
        try {
            return action.get();
        } catch (RuntimeException e) {
            return "Error: " + e.getMessage();
        }
    }
}
