package com.healthtracker.osgi.booking.shell;

import com.healthtracker.osgi.booking.api.BookingService;

import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.util.tracker.ServiceTracker;

import java.util.Hashtable;

public class Activator implements BundleActivator {

    private ServiceTracker<BookingService, BookingService> tracker;

    private ServiceRegistration<Object> registration;

    @Override
    public void start(BundleContext context) {

        tracker = new ServiceTracker<>(
                context,
                BookingService.class,
                null
        );

        tracker.open();

        Hashtable<String, Object> properties =
                new Hashtable<>();

        properties.put("osgi.command.scope", "booking");

        properties.put(
                "osgi.command.function",
                BookingCommands.FUNCTIONS
        );

        registration = context.registerService(
                Object.class,
                new BookingCommands(tracker),
                properties
        );

        System.out.println(
                "[booking-shell] Type 'booking:usage' "
                + "to see the booking commands");
    }

    @Override
    public void stop(BundleContext context) {

        registration.unregister();

        tracker.close();
    }
}
