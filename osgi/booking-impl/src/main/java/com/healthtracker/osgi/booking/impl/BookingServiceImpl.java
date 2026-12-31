package com.healthtracker.osgi.booking.impl;

import com.healthtracker.osgi.booking.api.BookingService;
import com.healthtracker.osgi.core.api.AuthService;
import com.healthtracker.osgi.core.api.UserService;
import com.healthtracker.osgi.core.api.Roles;
import com.healthtracker.osgi.core.api.User;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Supplier;

public class BookingServiceImpl implements BookingService {

    private final Supplier<AuthService> auth;
    private final Supplier<UserService> users;

    private final Map<Long, ClassView> classes =
            new LinkedHashMap<>();

    private final Map<Long, BookingView> bookings =
            new LinkedHashMap<>();

    private final Map<Long, AvailabilityView> slots =
            new LinkedHashMap<>();

    private final Map<Long, ConsultationView> consultations =
            new LinkedHashMap<>();

    private final Map<Long, Long> bookedSlots =
            new HashMap<>();

    private long nextClassId = 1;
    private long nextBookingId = 1;
    private long nextSlotId = 1;
    private long nextConsultationId = 1;

    public BookingServiceImpl(
            Supplier<AuthService> auth,
            Supplier<UserService> users) {

        this.auth = auth;
        this.users = users;
    }

    // View available classes

    @Override
    public synchronized List<ClassView> getClasses() {

        auth.get().requireLogin();

        return classes.values().stream()
                .filter(c -> c.startTime()
                        .isAfter(LocalDateTime.now()))
                .sorted(Comparator.comparing(ClassView::startTime))
                .map(this::classView)
                .toList();
    }

    // Create class

    @Override
    public synchronized ClassView createClass(
            String title,
            String description,
            LocalDateTime startTime,
            LocalDateTime endTime,
            int capacity) {

        User coach = auth.get().requireRole(Roles.COACH);

        if (title == null || title.isBlank()
                || title.length() > 255) {
            throw new IllegalArgumentException("Invalid title");
        }

        if (description != null && description.length() > 255) {
            throw new IllegalArgumentException("Description is too long");
        }

        if (capacity <= 0) {
            throw new IllegalArgumentException(
                    "Capacity must be greater than zero");
        }

        validateTime(startTime, endTime);

        checkSchedule(coach.getId(), startTime, endTime);

        ClassView item = new ClassView(
                nextClassId++,
                title.trim(),
                description,
                startTime,
                endTime,
                capacity,
                coach.getId(),
                displayName(coach),
                capacity
        );

        classes.put(item.id(), item);

        return item;
    }

    // View coach's classes

    @Override
    public synchronized List<ClassView> getMyClasses() {

        User coach = auth.get().requireRole(Roles.COACH);

        return classes.values().stream()
                .filter(c -> c.coachId() == coach.getId())
                .map(this::classView)
                .toList();
    }

    // Book class or join waiting list

    @Override
    public synchronized BookingView bookClass(
            long classId, boolean joinWaitlist) {

        User member = auth.get().requireRole(Roles.MEMBER);

        ClassView item = find(classes, classId);

        if (!item.startTime().isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "Class has already started");
        }

        BookingView previous = bookings.values().stream()
                .filter(b -> b.classId() == classId
                        && b.memberId() == member.getId())
                .findFirst()
                .orElse(null);

        if (previous != null
                && !"CANCELLED".equals(previous.status())) {
            throw new IllegalArgumentException(
                    "You have already booked this class");
        }

        String status = "CONFIRMED";

        if (classView(item).availableSpots() == 0) {

            if (!joinWaitlist) {
                throw new IllegalArgumentException(
                        "Class is full. Join the waiting list");
            }

            status = "WAITLISTED";
        }

        long bookingId = previous == null
                ? nextBookingId++ : previous.id();

        // Reinsert cancelled bookings at the end of the queue
        bookings.remove(bookingId);

        BookingView booking = new BookingView(
                bookingId,
                item.id(),
                item.title(),
                item.startTime(),
                item.endTime(),
                member.getId(),
                displayName(member),
                status,
                false
        );

        bookings.put(booking.id(), booking);

        return booking;
    }

    // View member bookings

    @Override
    public synchronized List<BookingView> getMyBookings() {

        User member = auth.get().requireRole(Roles.MEMBER);

        return bookings.values().stream()
                .filter(b -> b.memberId() == member.getId())
                .toList();
    }

    // Cancel and promote waiting member

    @Override
    public synchronized BookingView cancelBooking(long classId) {

        User member = auth.get().requireRole(Roles.MEMBER);

        ClassView item = find(classes, classId);

        BookingView booking = bookings.values().stream()
                .filter(b -> b.classId() == classId
                        && b.memberId() == member.getId())
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException("Booking not found"));

        if ("CANCELLED".equals(booking.status())) {
            throw new IllegalArgumentException(
                    "Booking already cancelled");
        }

        if (booking.checkedIn()
                || !item.startTime().isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "Booking cannot be cancelled");
        }

        BookingView cancelled =
                changeBooking(booking, "CANCELLED", false);

        if ("CONFIRMED".equals(booking.status())) {

            BookingView next = bookings.values().stream()
                    .filter(b -> b.classId() == classId
                            && "WAITLISTED".equals(b.status()))
                    .filter(b -> users.get().findById(b.memberId())
                            .filter(u -> !u.isSuspended()
                                    && Roles.MEMBER.equals(u.getRole()))
                            .isPresent())
                    .findFirst()
                    .orElse(null);

            if (next != null) {
                changeBooking(next, "CONFIRMED", false);
            }
        }

        return cancelled;
    }

    // View participants

    @Override
    public synchronized List<BookingView> getClassBookings(
            long classId) {

        User coach = auth.get().requireRole(Roles.COACH);

        ClassView item = find(classes, classId);

        requireOwner(coach, item.coachId());

        return bookings.values().stream()
                .filter(b -> b.classId() == classId)
                .toList();
    }

    // Record attendance

    @Override
    public synchronized BookingView checkIn(
            long classId, long bookingId) {

        User coach = auth.get().requireRole(Roles.COACH);

        ClassView item = find(classes, classId);

        requireOwner(coach, item.coachId());

        BookingView booking = find(bookings, bookingId);

        if (booking.classId() != classId
                || !"CONFIRMED".equals(booking.status())) {
            throw new IllegalArgumentException(
                    "Only confirmed participants can check in");
        }

        if (booking.checkedIn()) {
            throw new IllegalArgumentException(
                    "Member already checked in");
        }

        LocalDateTime now = LocalDateTime.now();

        if (now.isBefore(item.startTime().minusMinutes(30))
                || now.isAfter(item.endTime())) {
            throw new IllegalArgumentException(
                    "Check-in is not currently open");
        }

        return changeBooking(booking, "CONFIRMED", true);
    }

    // Add coach availability

    @Override
    public synchronized AvailabilityView addAvailability(
            LocalDateTime startTime,
            LocalDateTime endTime) {

        User coach = auth.get().requireRole(Roles.COACH);

        validateTime(startTime, endTime);

        checkSchedule(coach.getId(), startTime, endTime);

        AvailabilityView slot = new AvailabilityView(
                nextSlotId++,
                coach.getId(),
                displayName(coach),
                startTime,
                endTime,
                false
        );

        slots.put(slot.id(), slot);

        return slot;
    }

    // View available consultation slots

    @Override
    public synchronized List<AvailabilityView> getAvailableSlots() {

        auth.get().requireLogin();

        return slots.values().stream()
                .filter(s -> !bookedSlots.containsKey(s.id()))
                .filter(s -> s.startTime()
                        .isAfter(LocalDateTime.now()))
                .filter(s -> users.get().findById(s.coachId())
                        .filter(u -> !u.isSuspended()
                                && Roles.COACH.equals(u.getRole()))
                        .isPresent())
                .sorted(Comparator.comparing(
                        AvailabilityView::startTime))
                .map(this::slotView)
                .toList();
    }

    // View coach's own availability

    @Override
    public synchronized List<AvailabilityView> getMyAvailability() {

        User coach = auth.get().requireRole(Roles.COACH);

        return slots.values().stream()
                .filter(s -> s.coachId() == coach.getId())
                .map(this::slotView)
                .toList();
    }

    // Remove availability

    @Override
    public synchronized void removeAvailability(long slotId) {

        User coach = auth.get().requireRole(Roles.COACH);

        AvailabilityView slot = find(slots, slotId);

        requireOwner(coach, slot.coachId());

        if (bookedSlots.containsKey(slotId)) {
            throw new IllegalArgumentException(
                    "Slot already has a consultation");
        }

        slots.remove(slotId);
    }

    // Book consultation

    @Override
    public synchronized ConsultationView bookConsultation(
            long slotId) {

        User member = auth.get().requireRole(Roles.MEMBER);

        AvailabilityView slot = find(slots, slotId);

        if (!slot.startTime().isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Slot has expired");
        }

        if (bookedSlots.containsKey(slotId)) {
            throw new IllegalArgumentException(
                    "Slot is already booked");
        }

        User coach = users.get()
                .findById(slot.coachId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Coach not found"));

        if (coach.isSuspended()
                || !Roles.COACH.equals(coach.getRole())) {
            throw new IllegalArgumentException(
                    "Coach is not available");
        }

        for (ConsultationView existing : consultations.values()) {

            if (existing.memberId() == member.getId()
                    && overlaps(slot.startTime(), slot.endTime(),
                            existing.startTime(), existing.endTime())) {

                throw new IllegalArgumentException(
                        "Conflicting consultation");
            }
        }

        ConsultationView consultation = new ConsultationView(
                nextConsultationId++,
                member.getId(),
                displayName(member),
                coach.getId(),
                displayName(coach),
                slot.startTime(),
                slot.endTime(),
                "BOOKED",
                null
        );

        consultations.put(consultation.id(), consultation);
        bookedSlots.put(slotId, consultation.id());

        return consultation;
    }

    // View consultations

    @Override
    public synchronized List<ConsultationView> getMyConsultations() {

        User user = auth.get().requireRole(
                Roles.MEMBER, Roles.COACH);

        return consultations.values().stream()
                .filter(c -> Roles.COACH.equals(user.getRole())
                        ? c.coachId() == user.getId()
                        : c.memberId() == user.getId())
                .toList();
    }

    // Submit consultation feedback

    @Override
    public synchronized ConsultationView addFeedback(
            long consultationId, String feedback) {

        User coach = auth.get().requireRole(Roles.COACH);

        ConsultationView item =
                find(consultations, consultationId);

        requireOwner(coach, item.coachId());

        if (LocalDateTime.now().isBefore(item.endTime())) {
            throw new IllegalArgumentException(
                    "Consultation has not finished");
        }

        if (feedback == null || feedback.isBlank()
                || feedback.length() > 1000) {
            throw new IllegalArgumentException("Invalid feedback");
        }

        ConsultationView updated = new ConsultationView(
                item.id(),
                item.memberId(),
                item.memberName(),
                item.coachId(),
                item.coachName(),
                item.startTime(),
                item.endTime(),
                "COMPLETED",
                feedback.trim()
        );

        consultations.put(updated.id(), updated);

        return updated;
    }

    // Helper methods

    private ClassView classView(ClassView item) {

        long confirmed = bookings.values().stream()
                .filter(b -> b.classId() == item.id()
                        && "CONFIRMED".equals(b.status()))
                .count();

        return new ClassView(
                item.id(),
                item.title(),
                item.description(),
                item.startTime(),
                item.endTime(),
                item.capacity(),
                item.coachId(),
                item.coachName(),
                Math.max(0, item.capacity() - confirmed)
        );
    }

    private AvailabilityView slotView(AvailabilityView slot) {

        return new AvailabilityView(
                slot.id(),
                slot.coachId(),
                slot.coachName(),
                slot.startTime(),
                slot.endTime(),
                bookedSlots.containsKey(slot.id())
        );
    }

    private BookingView changeBooking(
            BookingView item, String status, boolean checkedIn) {

        BookingView updated = new BookingView(
                item.id(),
                item.classId(),
                item.classTitle(),
                item.startTime(),
                item.endTime(),
                item.memberId(),
                item.memberName(),
                status,
                checkedIn
        );

        bookings.put(updated.id(), updated);

        return updated;
    }

    private void validateTime(
            LocalDateTime start, LocalDateTime end) {

        if (start == null || end == null
                || !start.isAfter(LocalDateTime.now())
                || !end.isAfter(start)) {

            throw new IllegalArgumentException(
                    "Invalid date or time");
        }
    }

    private boolean overlaps(
            LocalDateTime start,
            LocalDateTime end,
            LocalDateTime otherStart,
            LocalDateTime otherEnd) {

        return start.isBefore(otherEnd)
                && end.isAfter(otherStart);
    }

    private void checkSchedule(
            long coachId,
            LocalDateTime start,
            LocalDateTime end) {

        for (ClassView item : classes.values()) {

            if (item.coachId() == coachId
                    && overlaps(start, end,
                            item.startTime(), item.endTime())) {

                throw new IllegalArgumentException(
                        "Overlapping wellness class");
            }
        }

        for (AvailabilityView slot : slots.values()) {

            if (slot.coachId() == coachId
                    && overlaps(start, end,
                            slot.startTime(), slot.endTime())) {

                throw new IllegalArgumentException(
                        "Overlapping coach availability");
            }
        }
    }

    private void requireOwner(User coach, long coachId) {

        if (coach.getId() != coachId) {
            throw new SecurityException("Access denied");
        }
    }

    private <T> T find(Map<Long, T> map, long id) {

        T item = map.get(id);

        if (item == null) {
            throw new IllegalArgumentException("Record not found");
        }

        return item;
    }

    private String displayName(User user) {

        String first = user.getFirstName() == null
                ? "" : user.getFirstName();

        String last = user.getLastName() == null
                ? "" : user.getLastName();

        String name = (first + " " + last).trim();

        return name.isEmpty()
                ? "User " + user.getId() : name;
    }
}
