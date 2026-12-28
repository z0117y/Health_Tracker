package com.healthtracker.osgi.health.impl;

import com.healthtracker.osgi.core.api.AuthService;
import com.healthtracker.osgi.health.api.HealthCalculatorService;
import com.healthtracker.osgi.health.api.HealthService;
import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.util.tracker.ServiceTracker;

// Finds the shared AuthService, then registers the two health services
public class Activator implements BundleActivator {

    private ServiceTracker<AuthService, AuthService> authTracker;
    private ServiceRegistration<HealthService> healthReg;
    private ServiceRegistration<HealthCalculatorService> calculatorReg;

    @Override
    public void start(BundleContext context) {
        authTracker = new ServiceTracker<>(context, AuthService.class, null);
        authTracker.open();

        calculatorReg = context.registerService(HealthCalculatorService.class, new HealthCalculator(), null);
        healthReg = context.registerService(HealthService.class, new HealthServiceImpl(this::auth), null);
        System.out.println("[health-impl] HealthService and HealthCalculatorService registered");
    }

    @Override
    public void stop(BundleContext context) {
        healthReg.unregister();
        calculatorReg.unregister();
        authTracker.close();
        System.out.println("[health-impl] Health services removed");
    }

    // Looks the service up each time it is needed, so a restarted core-impl is found again
    private AuthService auth() {
        AuthService s = authTracker.getService();
        if (s == null) {
            throw new IllegalStateException("AuthService is not available. Is core-impl started?");
        }
        return s;
    }
}
