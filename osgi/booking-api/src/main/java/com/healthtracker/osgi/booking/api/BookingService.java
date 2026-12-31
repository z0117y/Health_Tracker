package com.healthtracker.osgi.booking.api;

import java.time.LocalDateTime;
import java.util.List;

public interface BookingService {

    // Wellness classes

    List<ClassView> getClasses();

    ClassView createClass(
            String title,
            String description,
            LocalDateTime startTime,
            LocalDateTime endTime,
            int capacity);

    List<ClassView> getMyClasses();

    // Class bookings

    BookingView bookClass(long classId, boolean joinWaitlist);

    List<BookingView> getMyBookings();

    BookingView cancelBooking(long classId);

    // Attendance

    List<BookingView> getClassBookings(long classId);

    BookingView checkIn(long classId, long bookingId);

    // Coach availability

    AvailabilityView addAvailability(
            LocalDateTime startTime,
            LocalDateTime endTime);

    List<AvailabilityView> getAvailableSlots();

    List<AvailabilityView> getMyAvailability();

    void removeAvailability(long slotId);

    // Consultations

    ConsultationView bookConsultation(long slotId);

    List<ConsultationView> getMyConsultations();

    ConsultationView addFeedback(
            long consultationId, String feedback);

    // Data models

    record ClassView(
            long id,
            String title,
            String description,
            LocalDateTime startTime,
            LocalDateTime endTime,
            int capacity,
            long coachId,
            String coachName,
            long availableSpots) {}

    record BookingView(
            long id,
            long classId,
            String classTitle,
            LocalDateTime startTime,
            LocalDateTime endTime,
            long memberId,
            String memberName,
            String status,
            boolean checkedIn) {}

    record AvailabilityView(
            long id,
            long coachId,
            String coachName,
            LocalDateTime startTime,
            LocalDateTime endTime,
            boolean booked) {}

    record ConsultationView(
            long id,
            long memberId,
            String memberName,
            long coachId,
            String coachName,
            LocalDateTime startTime,
            LocalDateTime endTime,
            String status,
            String feedback) {}
}
