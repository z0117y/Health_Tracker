package com.healthtracker.osgi.profile.shell;

import com.healthtracker.osgi.profile.api.ProfileService;
import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import org.osgi.util.tracker.ServiceTracker;

import java.util.Hashtable;

// Adds the profile:* commands to the Gogo shell
public class Activator implements BundleActivator {

    private ServiceTracker<ProfileService, ProfileService> tracker;

    @Override
    public void start(BundleContext context) {
        tracker = new ServiceTracker<>(context, ProfileService.class, null);
        tracker.open();

        Hashtable<String, Object> props = new Hashtable<>();
        props.put("osgi.command.scope", "profile");
        props.put("osgi.command.function", ProfileCommands.FUNCTIONS);
        context.registerService(Object.class, new ProfileCommands(tracker), props);
        System.out.println("[profile-shell] Type 'profile:usage' to see the profile commands");
    }

    @Override
    public void stop(BundleContext context) {
        tracker.close();
    }
}
