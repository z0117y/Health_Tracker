package com.healthtracker.osgi.workout.api;

// One exercise in the catalogue (UC3.1)
public record Exercise(long id, String name, MuscleGroup muscleGroup, Difficulty difficulty,
                       Equipment equipment, double met) implements ExerciseInfo {

    @Override
    public String getName() { return name; }

    @Override
    public MuscleGroup getMuscleGroup() { return muscleGroup; }

    @Override
    public Equipment getEquipment() { return equipment; }

    @Override
    public double getMet() { return met; }
}
