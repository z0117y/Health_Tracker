
package com.healthtracker.osgi.booking.shell;

import com.healthtracker.osgi.booking.api.BookingService;

import org.osgi.util.tracker.ServiceTracker;

import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;

public class BookingCommands {

    static final String[] FUNCTIONS = {
            "usage",
            "classes",
            "createclass",
            "myclasses",
            "book",
            "waitlist",
            "mybookings",
            "cancel",
            "participants",
            "checkin",
            "addslot",
            "slots",
            "myslots",
            "removeslot",
            "consult",
            "consultations",
            "feedback"
    };

    private final ServiceTracker<BookingService, BookingService> tracker;

    public BookingCommands(
            ServiceTracker<BookingService, BookingService> tracker) {

        this.tracker = tracker;
    }

    // Display available commands

    public String usage() {

        return String.join("\n",
                "Module 5 - Wellness Class Booking",
                "Log in first using ht:login",
                "",
                "MEMBER COMMANDS:",
                "booking:classes",
                "booking:book <classId>",
                "booking:waitlist <classId>",
                "booking:mybookings",
                "booking:cancel <classId>",
                "booking:slots",
                "booking:consult <slotId>",
                "booking:consultations",
                "",
                "COACH COMMANDS:",
                "booking:createclass <title> <description> <start> <end> <capacity>",
                "booking:myclasses",
                "booking:participants <classId>",
                "booking:checkin <classId> <bookingId>",
                "booking:addslot <start> <end>",
                "booking:myslots",
                "booking:removeslot <slotId>",
                "booking:consultations",
                "booking:feedback <consultationId> <feedback>",
                "",
                "Date format: YYYY-MM-DDTHH:MM"
        );
    }

    // Wellness classes

    public String classes() {

        return run(() -> service().getClasses());
    }

    public String createclass(
            String title,
            String description,
            String start,
            String end,
            int capacity) {

        return run(() -> service().createClass(
                title,
                description,
                LocalDateTime.parse(start),
                LocalDateTime.parse(end),
                capacity));
    }

    public String myclasses() {

        return run(() -> service().getMyClasses());
    }

    // Class bookings and waiting list

    public String book(long classId) {

        return run(() -> service().bookClass(classId, false));
    }

    public String waitlist(long classId) {

        return run(() -> service().bookClass(classId, true));
    }

    public String mybookings() {

        return run(() -> service().getMyBookings());
    }

    public String cancel(long classId) {

        return run(() -> service().cancelBooking(classId));
    }

    // Attendance

    public String participants(long classId) {

        return run(() -> service().getClassBookings(classId));
    }

    public String checkin(long classId, long bookingId) {

        return run(() -> service().checkIn(classId, bookingId));
    }

    // Coach availability

    public String addslot(String start, String end) {

        return run(() -> service().addAvailability(
                LocalDateTime.parse(start),
                LocalDateTime.parse(end)));
    }

    public String slots() {

        return run(() -> service().getAvailableSlots());
    }

    public String myslots() {

        return run(() -> service().getMyAvailability());
    }

    public String removeslot(long slotId) {

        return run(() -> {

            service().removeAvailability(slotId);

            return "Availability removed successfully";
        });
    }

    // Consultations and feedback

    public String consult(long slotId) {

        return run(() -> service().bookConsultation(slotId));
    }

    public String consultations() {

        return run(() -> service().getMyConsultations());
    }

    public String feedback(
            long consultationId, String feedback) {

        return run(() -> service().addFeedback(
                consultationId, feedback));
    }

    // Service discovery

    private BookingService service() {

        BookingService service = tracker.getService();

        if (service == null) {

            throw new IllegalStateException(
                    "BookingService is not available");
        }

        return service;
    }

    // Format output and handle errors

    private String run(Supplier<?> action) {

        try {

            Object result = action.get();

            if (result instanceof List<?> items) {

                if (items.isEmpty()) {
                    return "No records found";
                }

                return String.join("\n",
                        items.stream()
                                .map(Object::toString)
                                .toList());
            }

            return String.valueOf(result);

        } catch (RuntimeException e) {

            return "Error: " + e.getMessage();
        }
    }
}
