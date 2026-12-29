package com.healthtracker.osgi.workout.api;

import java.time.LocalDate;
import java.util.List;

// OSGi service: all Module 3 use cases. Always works for the logged-in user.
// Throws SecurityException when something is not allowed, and IllegalArgumentException or
// IllegalStateException with a clear message when it cannot be done.
public interface WorkoutService {

    // Lets the shell remember who started a draft, without knowing core-api
    long currentUserId();

    // UC3.1 Search and Filter Exercises. A filter that is null is not used.
    List<Exercise> getExercises(String name, MuscleGroup muscle, Difficulty difficulty, Equipment equipment,
                                Double minMet, Double maxMet);

    // UC3.2 Build Workout Routine (includes UC3.3). Errors are never saved, warnings only when confirmed.
    List<Routine> getMyRoutines();

    List<Routine> getStarterRoutines();

    RoutineResult createRoutine(RoutineRequest request, boolean confirmed);

    RoutineResult updateRoutine(long routineId, RoutineRequest request, boolean confirmed);

    void deleteRoutine(long routineId);

    // Checks one row before the whole routine is saved, and returns its exercise
    Exercise checkItem(RoutineItemRequest item);

    // UC3.4 Assign Routine to Member (coach only). The member gets a copy.
    Routine assignRoutine(long routineId, long memberId);

    // UC3.5 Log Workout Session (member only). bodyWeightKg = null uses the biometric profile of Module 1.
    WorkoutSession logSession(LocalDate date, Double bodyWeightKg, List<SessionEntryRequest> entries);

    // Checks one row before the whole session is saved, and returns its exercise
    Exercise checkEntry(SessionEntryRequest entry);

    // Newest first
    List<WorkoutSession> getMySessions();

    void deleteSession(long sessionId);

    // UC3.6 View Exercise Progress and Records
    List<Exercise> getMyLoggedExercises();

    ProgressResponse getMyProgress(long exerciseId);

    // The coach assigned to this member, or an admin
    List<Exercise> getMemberLoggedExercises(long memberId);

    ProgressResponse getMemberProgress(long memberId, long exerciseId);

    // UC3.7 Get Workout Recommendation (member only)
    Recommendation recommend(FitnessGoal goal);
}
