package com.healthtracker.osgi.workout.impl;

import com.healthtracker.osgi.core.api.AuthService;
import com.healthtracker.osgi.profile.api.ProfileService;
import com.healthtracker.osgi.workout.api.WorkoutCalorieService;
import com.healthtracker.osgi.workout.api.WorkoutService;
import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.util.tracker.ServiceTracker;

// Finds the services of the core and Module 1, then registers the two Module 3 services in the OSGi service registry
public class Activator implements BundleActivator {

    private ServiceTracker<AuthService, AuthService> authTracker;
    private ServiceTracker<ProfileService, ProfileService> profileTracker;
    private ServiceRegistration<WorkoutService> workoutReg;
    private ServiceRegistration<WorkoutCalorieService> calorieReg;

    @Override
    public void start(BundleContext context) {
        authTracker = new ServiceTracker<>(context, AuthService.class, null);
        profileTracker = new ServiceTracker<>(context, ProfileService.class, null);
        authTracker.open();
        profileTracker.open();

        // Both are looked up each time they are needed, so a restarted bundle is found again.
        // ProfileService is optional: getService() returns null while profile-impl is stopped.
        WorkoutServiceImpl workout = new WorkoutServiceImpl(this::requireAuth, profileTracker::getService);
        workoutReg = context.registerService(WorkoutService.class, workout, null);
        calorieReg = context.registerService(WorkoutCalorieService.class, workout, null);
        System.out.println("[workout-impl] WorkoutService and WorkoutCalorieService registered");
    }

    @Override
    public void stop(BundleContext context) {
        calorieReg.unregister();
        workoutReg.unregister();
        profileTracker.close();
        authTracker.close();
        System.out.println("[workout-impl] Workout services removed");
    }

    // AuthService is required
    private AuthService requireAuth() {
        AuthService auth = authTracker.getService();
        if (auth == null) {
            throw new IllegalStateException("The core services are not available. Is core-impl started?");
        }
        return auth;
    }
}
