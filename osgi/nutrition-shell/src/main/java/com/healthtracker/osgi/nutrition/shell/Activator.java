package com.healthtracker.osgi.nutrition.shell;

import com.healthtracker.osgi.core.api.AuthService;
import com.healthtracker.osgi.nutrition.api.NutritionService;
import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import org.osgi.util.tracker.ServiceTracker;

import java.util.Hashtable;

// Registers the nutri:* commands with the Gogo shell.
// ServiceTrackers find NutritionService and the shared AuthService in the registry, so this bundle
// keeps working if a service bundle is stopped and started again.
public class Activator implements BundleActivator {

    private ServiceTracker<NutritionService, NutritionService> tracker;
    private ServiceTracker<AuthService, AuthService> authTracker;

    @Override
    public void start(BundleContext context) {
        tracker = new ServiceTracker<>(context, NutritionService.class, null);
        tracker.open();
        authTracker = new ServiceTracker<>(context, AuthService.class, null);   // shared login (core-impl)
        authTracker.open();

        Hashtable<String, Object> props = new Hashtable<>();
        props.put("osgi.command.scope", "nutri");
        props.put("osgi.command.function", NutritionCommands.FUNCTIONS);
        context.registerService(Object.class, new NutritionCommands(tracker, authTracker), props);

        System.out.println("[nutrition-shell] Type 'nutri:usage' to see the nutrition commands");
    }

    @Override
    public void stop(BundleContext context) {
        tracker.close();
        authTracker.close();
    }
}
