package com.healthtracker.osgi.workout.impl;

import com.healthtracker.osgi.workout.api.*;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

// UC3.3: checks the rest days and the weekly volume of a routine.
// Plain Java, no Spring, so it can be reused in OSGi.
public class RoutineValidator {

    private static final int MAX_WEEKLY_SETS = 20; // for one muscle group

    public ValidationResult validate(Collection<DayOfWeek> restDays, List<PlannedExercise> items) {
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        if (restDays.isEmpty()) {
            errors.add("Choose at least one rest day");
        }
        for (PlannedExercise item : items) {
            if (restDays.contains(item.day())) {
                errors.add(item.day() + " is a rest day, but it has " + item.exercise().getName());
            }
        }

        for (MuscleGroup muscle : MuscleGroup.values()) {
            if (muscle == MuscleGroup.CARDIO) {
                continue; // cardio has no weekly limit and can be done every day
            }

            int sets = 0;
            Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class); // keeps the days in week order
            for (PlannedExercise item : items) {
                if (item.exercise().getMuscleGroup() == muscle) {
                    sets += item.sets();
                    days.add(item.day());
                }
            }

            if (sets > MAX_WEEKLY_SETS) {
                errors.add(muscle + " has " + sets + " sets a week. The limit is " + MAX_WEEKLY_SETS);
            }
            for (DayOfWeek day : days) {
                DayOfWeek next = day.plus(1); // the day after SUNDAY is MONDAY
                if (days.contains(next)) {
                    warnings.add(muscle + " is trained on " + day + " and " + next
                            + ". Rest it for a day in between");
                }
            }
        }
        return new ValidationResult(errors, warnings);
    }
}
