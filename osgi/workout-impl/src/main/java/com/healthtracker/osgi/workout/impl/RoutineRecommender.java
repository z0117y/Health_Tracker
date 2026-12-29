package com.healthtracker.osgi.workout.impl;

import com.healthtracker.osgi.workout.api.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// UC3.7: recommends what to train today with simple rules.
//  1. Keep the routines with the member's goal.
//  2. A training day is allowed if all its muscle groups were last trained 2 or more days ago.
//     Cardio and muscle groups that were never trained count as 7 days.
//  3. The gap of a day is the rest of its least rested muscle group. Keep the best day of each routine.
//     More than 7 days counts as 7, so a muscle rested for 10 days does not beat one that was never trained.
//  4. Sort by gap (largest first), then difficulty (easiest first), then routine id. Return up to 3.
// Plain Java, no Spring, so it can be reused in OSGi.
public class RoutineRecommender {

    private static final int MIN_REST_DAYS = 2;
    private static final int FULLY_RESTED = 7;
    private static final int MAX_RESULTS = 3;

    // lastTrained: the last date each muscle group was trained. A group that was never trained is not in the map.
    public Recommendation recommend(FitnessGoal goal, List<RoutineCandidate> routines,
                                    Map<MuscleGroup, LocalDate> lastTrained, LocalDate today) {
        List<RoutineCandidate> matching = routines.stream().filter(r -> r.goal() == goal).toList();
        if (matching.isEmpty()) {
            return new Recommendation(false, "No routine has this goal", List.of());
        }

        List<RecommendedDay> days = new ArrayList<>();
        for (RoutineCandidate routine : matching) {
            RecommendedDay best = bestDay(routine, lastTrained, today);
            if (best != null) {
                days.add(best);
            }
        }
        if (days.isEmpty()) {
            return new Recommendation(true, "Your muscles are still recovering. Take a rest day.", List.of());
        }

        days.sort(Comparator.comparing(RecommendedDay::daysRested).reversed()
                .thenComparing(RecommendedDay::difficulty)
                .thenComparing(RecommendedDay::routineId));
        return new Recommendation(false, "", days.stream().limit(MAX_RESULTS).toList());
    }

    // The allowed day with the largest gap, or null if no day is allowed. On a tie, the earlier day of the week wins.
    private RecommendedDay bestDay(RoutineCandidate routine, Map<MuscleGroup, LocalDate> lastTrained, LocalDate today) {
        RecommendedDay best = null;
        for (DayOfWeek day : DayOfWeek.values()) {
            Set<MuscleGroup> muscles = EnumSet.noneOf(MuscleGroup.class);
            for (PlannedExercise item : routine.items()) {
                if (item.day() == day) {
                    muscles.add(item.exercise().getMuscleGroup());
                }
            }
            if (muscles.isEmpty()) {
                continue; // not a training day
            }

            int gap = Integer.MAX_VALUE;
            for (MuscleGroup muscle : muscles) {
                gap = Math.min(gap, daysRested(muscle, lastTrained, today));
            }
            int rankedGap = Math.min(gap, FULLY_RESTED); // the reason still shows the real number of days
            if (gap >= MIN_REST_DAYS && (best == null || rankedGap > best.daysRested())) {
                best = new RecommendedDay(routine.id(), routine.name(), routine.difficulty(), day, rankedGap,
                        reason(muscles, gap, lastTrained, today));
            }
        }
        return best;
    }

    private int daysRested(MuscleGroup muscle, Map<MuscleGroup, LocalDate> lastTrained, LocalDate today) {
        if (!needsRest(muscle, lastTrained)) {
            return FULLY_RESTED;
        }
        return (int) ChronoUnit.DAYS.between(lastTrained.get(muscle), today);
    }

    // Cardio needs no rest, and a muscle group that was never trained has nothing to recover from
    private boolean needsRest(MuscleGroup muscle, Map<MuscleGroup, LocalDate> lastTrained) {
        return muscle != MuscleGroup.CARDIO && lastTrained.get(muscle) != null;
    }

    // Names the least rested muscle groups, e.g. "CHEST, ARMS rested for 3 days".
    // If the 7 days only come from cardio or never-trained groups, it does not claim a number of days.
    private String reason(Set<MuscleGroup> muscles, int gap, Map<MuscleGroup, LocalDate> lastTrained, LocalDate today) {
        List<MuscleGroup> leastRested = muscles.stream()
                .filter(m -> needsRest(m, lastTrained) && daysRested(m, lastTrained, today) == gap)
                .toList();
        if (leastRested.isEmpty()) {
            return names(muscles) + " ready to train";
        }
        return names(leastRested) + " rested for " + gap + " days";
    }

    private String names(Iterable<MuscleGroup> muscles) {
        List<String> names = new ArrayList<>();
        muscles.forEach(m -> names.add(m.name()));
        return String.join(", ", names);
    }
}
