package com.healthtracker.osgi.health.shell;

import com.healthtracker.osgi.health.api.HealthCalculatorService;
import com.healthtracker.osgi.health.api.HealthService;
import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import org.osgi.util.tracker.ServiceTracker;

import java.util.Hashtable;

// Adds the health:* commands to the Gogo shell
public class Activator implements BundleActivator {

    private ServiceTracker<HealthService, HealthService> healthTracker;
    private ServiceTracker<HealthCalculatorService, HealthCalculatorService> calculatorTracker;

    @Override
    public void start(BundleContext context) {
        healthTracker = new ServiceTracker<>(context, HealthService.class, null);
        calculatorTracker = new ServiceTracker<>(context, HealthCalculatorService.class, null);
        healthTracker.open();
        calculatorTracker.open();

        Hashtable<String, Object> props = new Hashtable<>();
        props.put("osgi.command.scope", "health");
        props.put("osgi.command.function", HealthCommands.FUNCTIONS);
        context.registerService(Object.class, new HealthCommands(healthTracker, calculatorTracker), props);
        System.out.println("[health-shell] Type 'health:usage' to see the health record commands");
    }

    @Override
    public void stop(BundleContext context) {
        healthTracker.close();
        calculatorTracker.close();
    }
}
