package com.healthtracker.osgi.workout.impl;

import com.healthtracker.osgi.workout.api.*;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

// UC3.5 and UC3.6: records, volume and trend of ONE exercise.
// What is measured depends on the exercise:
//   cardio          -> minutes
//   bodyweight      -> reps
//   everything else -> weight, and the estimated one-rep max (1RM)
// Plain Java, no Spring, so it can be reused in OSGi.
public class ProgressAnalyser {

    private static final int TREND_SESSIONS = 3;
    private static final double TREND_LIMIT = 0.025; // 2.5%

    // Best results and trend over all sessions with this exercise (UC3.6)
    public ExerciseProgress analyse(ExerciseInfo exercise, List<SessionResult> sessions) {
        Trend trend = trend(exercise, sessions);
        return new ExerciseProgress(best(exercise, sessions), bestOneRepMax(exercise, sessions), trend, tip(trend));
    }

    // Estimated 1RM: the heaviest weight that could be lifted once, to 1 decimal
    public double oneRepMax(double weightKg, int reps) {
        if (reps == 1) {
            return weightKg;
        }
        return CalorieCalculator.round(weightKg * (1 + reps / 30.0));
    }

    // Total work of one session: minutes, sets x reps, or sets x reps x weight
    public double volume(ExerciseInfo exercise, SessionResult session) {
        double volume = 0;
        for (EntryResult entry : session.entries()) {
            if (isCardio(exercise)) {
                volume += entry.minutes();
            } else if (isBodyweight(exercise)) {
                volume += entry.sets() * entry.reps();
            } else {
                volume += entry.sets() * entry.reps() * entry.weightKg();
            }
        }
        return volume;
    }

    // UC3.5: is this new entry better than every session on or before its date?
    // "sessions" are the ones already saved, without the new one.
    // The first session is the starting point, so it is not a record. An equal result is not a record.
    public boolean isNewRecord(ExerciseInfo exercise, EntryResult entry, LocalDate date, List<SessionResult> sessions) {
        List<SessionResult> earlier = sessions.stream().filter(s -> !s.date().isAfter(date)).toList();
        if (earlier.isEmpty()) {
            return false;
        }
        return result(exercise, entry) > best(exercise, earlier)
                || oneRepMaxOf(exercise, entry) > bestOneRepMax(exercise, earlier);
    }

    // UC3.6: compares the volume of the newest session with the oldest of the last 3
    public Trend trend(ExerciseInfo exercise, List<SessionResult> sessions) {
        if (sessions.size() < TREND_SESSIONS) {
            return Trend.NOT_ENOUGH_DATA;
        }
        List<SessionResult> sorted = sessions.stream()
                .sorted(Comparator.comparing(SessionResult::date).thenComparing(SessionResult::sessionId))
                .toList();
        double oldest = volume(exercise, sorted.get(sorted.size() - TREND_SESSIONS));
        double newest = volume(exercise, sorted.get(sorted.size() - 1));
        if (oldest == 0) {
            return Trend.NOT_ENOUGH_DATA; // cannot divide by 0
        }

        double change = (newest - oldest) / oldest;
        if (change > TREND_LIMIT) {
            return Trend.PROGRESSING;
        }
        if (change < -TREND_LIMIT) {
            return Trend.DECLINING;
        }
        return Trend.PLATEAU;
    }

    public String tip(Trend trend) {
        return switch (trend) {
            case PROGRESSING -> "Good progress. Keep the same plan.";
            case PLATEAU -> "Try 1-2 more reps, or a little more weight.";
            case DECLINING -> "Take an extra rest day, or use less weight.";
            case NOT_ENOUGH_DATA -> "";
        };
    }

    // ---------- helpers ----------

    private double best(ExerciseInfo exercise, List<SessionResult> sessions) {
        double best = 0;
        for (SessionResult session : sessions) {
            for (EntryResult entry : session.entries()) {
                best = Math.max(best, result(exercise, entry));
            }
        }
        return best;
    }

    private double bestOneRepMax(ExerciseInfo exercise, List<SessionResult> sessions) {
        double best = 0;
        for (SessionResult session : sessions) {
            for (EntryResult entry : session.entries()) {
                best = Math.max(best, oneRepMaxOf(exercise, entry));
            }
        }
        return best;
    }

    // The number that counts for this exercise: minutes, reps or kg
    private double result(ExerciseInfo exercise, EntryResult entry) {
        if (isCardio(exercise)) {
            return entry.minutes();
        }
        return isBodyweight(exercise) ? entry.reps() : entry.weightKg();
    }

    // Only exercises with weights have a 1RM
    private double oneRepMaxOf(ExerciseInfo exercise, EntryResult entry) {
        if (isCardio(exercise) || isBodyweight(exercise)) {
            return 0;
        }
        return oneRepMax(entry.weightKg(), entry.reps());
    }

    private boolean isCardio(ExerciseInfo exercise) {
        return exercise.getMuscleGroup() == MuscleGroup.CARDIO;
    }

    private boolean isBodyweight(ExerciseInfo exercise) {
        return exercise.getEquipment() == Equipment.BODYWEIGHT;
    }
}
