package com.healthtracker.osgi.workout.shell;

import com.healthtracker.osgi.workout.api.WorkoutService;
import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import org.osgi.util.tracker.ServiceTracker;

import java.util.Hashtable;

// Adds the workout:* commands to the Gogo shell
public class Activator implements BundleActivator {

    private ServiceTracker<WorkoutService, WorkoutService> tracker;

    @Override
    public void start(BundleContext context) {
        tracker = new ServiceTracker<>(context, WorkoutService.class, null);
        tracker.open();

        Hashtable<String, Object> props = new Hashtable<>();
        props.put("osgi.command.scope", "workout");
        props.put("osgi.command.function", WorkoutCommands.FUNCTIONS);
        context.registerService(Object.class, new WorkoutCommands(tracker::getService), props);
        System.out.println("[workout-shell] Type 'workout:usage' to see the workout commands");
    }

    @Override
    public void stop(BundleContext context) {
        tracker.close();
    }
}
