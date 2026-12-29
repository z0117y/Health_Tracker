package com.healthtracker.api.controller;

import com.healthtracker.api.dto.workout.*;
import com.healthtracker.api.model.workout.Exercise;
import com.healthtracker.api.model.workout.Routine;
import com.healthtracker.api.model.workout.WorkoutSession;
import com.healthtracker.api.service.WorkoutService;
import com.healthtracker.api.workout.logic.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Module 3 (Workout) REST API. Every URL starts with /api/workout.
@RestController
@RequestMapping("/api/workout")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class WorkoutController {

    private final WorkoutService workoutService;

    // UC3.1: e.g. /exercises?muscle=CHEST&difficulty=BEGINNER
    @GetMapping("/exercises")
    public List<Exercise> getExercises(@RequestParam(required = false) String name,
                                       @RequestParam(required = false) MuscleGroup muscle,
                                       @RequestParam(required = false) Difficulty difficulty,
                                       @RequestParam(required = false) Equipment equipment,
                                       @RequestParam(required = false) Double minMet,
                                       @RequestParam(required = false) Double maxMet) {
        return workoutService.getExercises(name, muscle, difficulty, equipment, minMet, maxMet);
    }

    // UC3.2 + UC3.3: my routines. A routine with errors is not saved, one with warnings only after confirming.
    @GetMapping("/routines")
    public List<Routine> getMyRoutines() {
        return workoutService.getMyRoutines();
    }

    @PostMapping("/routines")
    public RoutineResult createRoutine(@RequestBody RoutineRequest request) {
        return workoutService.createRoutine(request);
    }

    @PutMapping("/routines/{id}")
    public RoutineResult updateRoutine(@PathVariable Long id, @RequestBody RoutineRequest request) {
        return workoutService.updateRoutine(id, request);
    }

    @DeleteMapping("/routines/{id}")
    public ResponseEntity<Void> deleteRoutine(@PathVariable Long id) {
        workoutService.deleteRoutine(id);
        return ResponseEntity.noContent().build();
    }

    // UC3.4: a coach gives a copy of their routine to an assigned member
    @PostMapping("/routines/{id}/assign")
    public Routine assign(@PathVariable Long id, @RequestBody AssignRequest request) {
        return workoutService.assign(id, request.memberId());
    }

    // UC3.5: log a session, see the history, delete a session
    @PostMapping("/sessions")
    public WorkoutSession logSession(@RequestBody SessionRequest request) {
        return workoutService.logSession(request);
    }

    @GetMapping("/sessions")
    public List<WorkoutSession> getMySessions() {
        return workoutService.getMySessions();
    }

    @DeleteMapping("/sessions/{id}")
    public ResponseEntity<Void> deleteSession(@PathVariable Long id) {
        workoutService.deleteSession(id);
        return ResponseEntity.noContent().build();
    }

    // UC3.6: the exercises I have logged, then the progress of one of them
    @GetMapping("/progress")
    public List<Exercise> getMyLoggedExercises() {
        return workoutService.getMyLoggedExercises();
    }

    @GetMapping("/progress/{exerciseId}")
    public ProgressResponse getMyProgress(@PathVariable Long exerciseId) {
        return workoutService.getMyProgress(exerciseId);
    }

    // UC3.6: a coach views the progress of an assigned member
    @GetMapping("/members/{memberId}/progress")
    public List<Exercise> getMemberLoggedExercises(@PathVariable Long memberId) {
        return workoutService.getMemberLoggedExercises(memberId);
    }

    @GetMapping("/members/{memberId}/progress/{exerciseId}")
    public ProgressResponse getMemberProgress(@PathVariable Long memberId, @PathVariable Long exerciseId) {
        return workoutService.getMemberProgress(memberId, exerciseId);
    }

    // UC3.7: starter routines, and what to train today
    @GetMapping("/routines/starter")
    public List<Routine> getStarterRoutines() {
        return workoutService.getStarterRoutines();
    }

    @GetMapping("/recommendations")
    public Recommendation recommend(@RequestParam FitnessGoal goal) {
        return workoutService.recommend(goal);
    }
}
