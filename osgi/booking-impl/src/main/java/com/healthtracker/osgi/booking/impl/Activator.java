package com.healthtracker.osgi.booking.impl;

import com.healthtracker.osgi.booking.api.BookingService;
import com.healthtracker.osgi.core.api.AuthService;
import com.healthtracker.osgi.core.api.UserService;

import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.util.tracker.ServiceTracker;

import java.util.function.Supplier;

public class Activator implements BundleActivator {

    private ServiceTracker<AuthService, AuthService> authTracker;

    private ServiceTracker<UserService, UserService> userTracker;

    private ServiceRegistration<BookingService> registration;

    @Override
    public void start(BundleContext context) {

        authTracker = new ServiceTracker<>(
                context, AuthService.class, null);

        userTracker = new ServiceTracker<>(
                context, UserService.class, null);

        authTracker.open();
        userTracker.open();

        BookingService service = new BookingServiceImpl(
                find(authTracker),
                find(userTracker)
        );

        registration = context.registerService(
                BookingService.class,
                service,
                null
        );

        System.out.println(
                "[booking-impl] BookingService registered");
    }

    @Override
    public void stop(BundleContext context) {

        registration.unregister();

        authTracker.close();
        userTracker.close();

        System.out.println(
                "[booking-impl] BookingService removed");
    }

    private <T> Supplier<T> find(
            ServiceTracker<T, T> tracker) {

        return () -> {

            T service = tracker.getService();

            if (service == null) {
                throw new IllegalStateException(
                        "Core service is not available");
            }

            return service;
        };
    }
}
