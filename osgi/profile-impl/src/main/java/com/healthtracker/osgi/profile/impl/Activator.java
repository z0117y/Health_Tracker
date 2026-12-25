package com.healthtracker.osgi.profile.impl;

import com.healthtracker.osgi.core.api.AuditService;
import com.healthtracker.osgi.core.api.AuthService;
import com.healthtracker.osgi.core.api.UserService;
import com.healthtracker.osgi.profile.api.BodyCalculatorService;
import com.healthtracker.osgi.profile.api.ProfileService;
import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.util.tracker.ServiceTracker;

import java.util.function.Supplier;

// Finds the core services, then registers the two Module 1 services in the OSGi service registry
public class Activator implements BundleActivator {

    private ServiceTracker<AuthService, AuthService> authTracker;
    private ServiceTracker<UserService, UserService> userTracker;
    private ServiceTracker<AuditService, AuditService> auditTracker;
    private ServiceRegistration<BodyCalculatorService> calculatorReg;
    private ServiceRegistration<ProfileService> profileReg;

    @Override
    public void start(BundleContext context) {
        authTracker = new ServiceTracker<>(context, AuthService.class, null);
        userTracker = new ServiceTracker<>(context, UserService.class, null);
        auditTracker = new ServiceTracker<>(context, AuditService.class, null);
        authTracker.open();
        userTracker.open();
        auditTracker.open();

        BodyCalculator calculator = new BodyCalculator();
        calculatorReg = context.registerService(BodyCalculatorService.class, calculator, null);
        profileReg = context.registerService(ProfileService.class, new ProfileServiceImpl(calculator,
                find(authTracker), find(userTracker), find(auditTracker)), null);
        System.out.println("[profile-impl] ProfileService and BodyCalculatorService registered");
    }

    @Override
    public void stop(BundleContext context) {
        profileReg.unregister();
        calculatorReg.unregister();
        auditTracker.close();
        userTracker.close();
        authTracker.close();
        System.out.println("[profile-impl] Profile services removed");
    }

    // Looks the service up each time it is needed, so a restarted core-impl is found again
    private <T> Supplier<T> find(ServiceTracker<T, T> tracker) {
        return () -> {
            T service = tracker.getService();
            if (service == null) {
                throw new IllegalStateException("The core services are not available. Is core-impl started?");
            }
            return service;
        };
    }
}
