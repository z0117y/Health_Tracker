package com.healthtracker.osgi.workout.impl;

import com.healthtracker.osgi.workout.api.*;

import java.time.DayOfWeek;
import java.util.Arrays;
import java.util.List;

// The same 25 exercises and 6 starter routines as the Spring Boot data-workout.sql.
// MET values: 2024 Adult Compendium of Physical Activities, Conditioning Exercise.
class SeedWorkouts {

    static final List<Exercise> EXERCISES = List.of(
            new Exercise(1, "Push Up", MuscleGroup.CHEST, Difficulty.BEGINNER, Equipment.BODYWEIGHT, 3.8),
            new Exercise(2, "Bench Press", MuscleGroup.CHEST, Difficulty.INTERMEDIATE, Equipment.BARBELL, 3.5),
            new Exercise(3, "Dumbbell Fly", MuscleGroup.CHEST, Difficulty.INTERMEDIATE, Equipment.DUMBBELL, 3.5),
            new Exercise(4, "Machine Chest Press", MuscleGroup.CHEST, Difficulty.BEGINNER, Equipment.MACHINE, 3.5),
            new Exercise(5, "Pull Up", MuscleGroup.BACK, Difficulty.ADVANCED, Equipment.BODYWEIGHT, 3.8),
            new Exercise(6, "Lat Pulldown", MuscleGroup.BACK, Difficulty.BEGINNER, Equipment.MACHINE, 3.5),
            new Exercise(7, "Barbell Row", MuscleGroup.BACK, Difficulty.INTERMEDIATE, Equipment.BARBELL, 3.5),
            new Exercise(8, "Deadlift", MuscleGroup.BACK, Difficulty.ADVANCED, Equipment.BARBELL, 5.0),
            new Exercise(9, "Bodyweight Squat", MuscleGroup.LEGS, Difficulty.BEGINNER, Equipment.BODYWEIGHT, 3.0),
            new Exercise(10, "Barbell Squat", MuscleGroup.LEGS, Difficulty.INTERMEDIATE, Equipment.BARBELL, 5.0),
            new Exercise(11, "Lunge", MuscleGroup.LEGS, Difficulty.BEGINNER, Equipment.BODYWEIGHT, 3.8),
            new Exercise(12, "Leg Press", MuscleGroup.LEGS, Difficulty.BEGINNER, Equipment.MACHINE, 3.5),
            new Exercise(13, "Kettlebell Swing", MuscleGroup.LEGS, Difficulty.INTERMEDIATE, Equipment.KETTLEBELL, 9.8),
            new Exercise(14, "Shoulder Press", MuscleGroup.SHOULDERS, Difficulty.BEGINNER, Equipment.DUMBBELL, 3.5),
            new Exercise(15, "Lateral Raise", MuscleGroup.SHOULDERS, Difficulty.BEGINNER, Equipment.DUMBBELL, 3.5),
            new Exercise(16, "Dumbbell Curl", MuscleGroup.ARMS, Difficulty.BEGINNER, Equipment.DUMBBELL, 3.5),
            new Exercise(17, "Triceps Pushdown", MuscleGroup.ARMS, Difficulty.BEGINNER, Equipment.MACHINE, 3.5),
            new Exercise(18, "Crunch", MuscleGroup.CORE, Difficulty.BEGINNER, Equipment.BODYWEIGHT, 2.8),
            new Exercise(19, "Sit Up", MuscleGroup.CORE, Difficulty.INTERMEDIATE, Equipment.BODYWEIGHT, 3.8),
            new Exercise(20, "Jumping Jack", MuscleGroup.CARDIO, Difficulty.BEGINNER, Equipment.BODYWEIGHT, 7.5),
            new Exercise(21, "Burpee", MuscleGroup.CARDIO, Difficulty.ADVANCED, Equipment.BODYWEIGHT, 7.5),
            new Exercise(22, "Rope Jumping", MuscleGroup.CARDIO, Difficulty.INTERMEDIATE, Equipment.OTHER, 11.0),
            new Exercise(23, "Rowing Machine", MuscleGroup.CARDIO, Difficulty.BEGINNER, Equipment.MACHINE, 5.0),
            new Exercise(24, "Elliptical Trainer", MuscleGroup.CARDIO, Difficulty.BEGINNER, Equipment.MACHINE, 5.0),
            new Exercise(25, "Stair Climber", MuscleGroup.CARDIO, Difficulty.INTERMEDIATE, Equipment.MACHINE, 9.3));

    // They belong to nobody (userId is null)
    static final List<Routine> ROUTINES = List.of(
            routine(1, "Full Body Basics", FitnessGoal.STAY_FIT, Difficulty.BEGINNER,
                    item(DayOfWeek.MONDAY, "Push Up", 3, 10),
                    item(DayOfWeek.MONDAY, "Bodyweight Squat", 3, 15),
                    item(DayOfWeek.MONDAY, "Crunch", 3, 15),
                    item(DayOfWeek.WEDNESDAY, "Lat Pulldown", 3, 12),
                    item(DayOfWeek.WEDNESDAY, "Lunge", 3, 10),
                    item(DayOfWeek.WEDNESDAY, "Shoulder Press", 3, 10),
                    item(DayOfWeek.FRIDAY, "Machine Chest Press", 3, 12),
                    item(DayOfWeek.FRIDAY, "Leg Press", 3, 12),
                    item(DayOfWeek.FRIDAY, "Sit Up", 3, 12)),
            routine(2, "Push Pull Legs", FitnessGoal.BUILD_MUSCLE, Difficulty.INTERMEDIATE,
                    item(DayOfWeek.MONDAY, "Bench Press", 4, 8),
                    item(DayOfWeek.MONDAY, "Shoulder Press", 3, 10),
                    item(DayOfWeek.MONDAY, "Triceps Pushdown", 3, 12),
                    item(DayOfWeek.WEDNESDAY, "Barbell Row", 4, 8),
                    item(DayOfWeek.WEDNESDAY, "Lat Pulldown", 3, 10),
                    item(DayOfWeek.WEDNESDAY, "Dumbbell Curl", 3, 12),
                    item(DayOfWeek.FRIDAY, "Barbell Squat", 4, 8),
                    item(DayOfWeek.FRIDAY, "Leg Press", 3, 12),
                    item(DayOfWeek.FRIDAY, "Crunch", 3, 15)),
            routine(3, "Upper Lower Strength", FitnessGoal.BUILD_MUSCLE, Difficulty.ADVANCED,
                    item(DayOfWeek.MONDAY, "Bench Press", 5, 5),
                    item(DayOfWeek.MONDAY, "Pull Up", 4, 6),
                    item(DayOfWeek.TUESDAY, "Barbell Squat", 5, 5),
                    item(DayOfWeek.TUESDAY, "Sit Up", 3, 15),
                    item(DayOfWeek.THURSDAY, "Barbell Row", 4, 8),
                    item(DayOfWeek.THURSDAY, "Dumbbell Fly", 3, 10),
                    item(DayOfWeek.THURSDAY, "Lateral Raise", 3, 12),
                    item(DayOfWeek.FRIDAY, "Leg Press", 4, 10),
                    item(DayOfWeek.FRIDAY, "Lunge", 3, 12)),
            routine(4, "Fat Burn Circuit", FitnessGoal.LOSE_WEIGHT, Difficulty.BEGINNER,
                    item(DayOfWeek.MONDAY, "Jumping Jack", 4, 30),
                    item(DayOfWeek.MONDAY, "Bodyweight Squat", 3, 15),
                    item(DayOfWeek.WEDNESDAY, "Rowing Machine", 1, 1),
                    item(DayOfWeek.WEDNESDAY, "Push Up", 3, 10),
                    item(DayOfWeek.FRIDAY, "Elliptical Trainer", 1, 1),
                    item(DayOfWeek.FRIDAY, "Crunch", 3, 20)),
            routine(5, "Kettlebell Burn", FitnessGoal.LOSE_WEIGHT, Difficulty.INTERMEDIATE,
                    item(DayOfWeek.TUESDAY, "Kettlebell Swing", 5, 15),
                    item(DayOfWeek.TUESDAY, "Sit Up", 3, 12),
                    item(DayOfWeek.THURSDAY, "Burpee", 4, 12),
                    item(DayOfWeek.THURSDAY, "Push Up", 3, 12),
                    item(DayOfWeek.SATURDAY, "Stair Climber", 1, 1),
                    item(DayOfWeek.SATURDAY, "Lunge", 3, 12)),
            routine(6, "Cardio Builder", FitnessGoal.IMPROVE_ENDURANCE, Difficulty.BEGINNER,
                    item(DayOfWeek.MONDAY, "Rowing Machine", 1, 1),
                    item(DayOfWeek.TUESDAY, "Elliptical Trainer", 1, 1),
                    item(DayOfWeek.THURSDAY, "Rope Jumping", 1, 1),
                    item(DayOfWeek.FRIDAY, "Stair Climber", 1, 1),
                    item(DayOfWeek.SATURDAY, "Rowing Machine", 1, 1)));

    private SeedWorkouts() {
    }

    private static RoutineItem item(DayOfWeek day, String exercise, int sets, int reps) {
        Exercise found = EXERCISES.stream().filter(e -> e.name().equals(exercise)).findFirst().orElseThrow();
        return new RoutineItem(found, day, sets, reps);
    }

    // Every day without an exercise is a rest day
    private static Routine routine(long id, String name, FitnessGoal goal, Difficulty difficulty, RoutineItem... items) {
        List<DayOfWeek> restDays = Arrays.stream(DayOfWeek.values())
                .filter(day -> Arrays.stream(items).noneMatch(i -> i.day() == day)).toList();
        return new Routine(id, null, name, goal, difficulty, restDays, List.of(items), null, null);
    }
}
