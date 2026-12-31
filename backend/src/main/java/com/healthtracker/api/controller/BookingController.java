package com.healthtracker.api.controller;

import com.healthtracker.api.service.BookingService;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/booking")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class BookingController {

    private final BookingService bookingService;

    // Wellness classes

    @GetMapping("/classes")
    public List<BookingService.ClassView> getClasses() {
        return bookingService.getClasses();
    }

    @PostMapping("/classes")
    public BookingService.ClassView createClass(
            @RequestBody ClassRequest request) {

        return bookingService.createClass(
                request.title(),
                request.description(),
                request.startTime(),
                request.endTime(),
                request.capacity());
    }

    @GetMapping("/my-classes")
    public List<BookingService.ClassView> getMyClasses() {
        return bookingService.getMyClasses();
    }

    // Class bookings and waiting list

    @PostMapping("/classes/{classId}/book")
    public BookingService.BookingView bookClass(
            @PathVariable Long classId,
            @RequestParam(defaultValue = "false")
            boolean joinWaitlist) {

        return bookingService.bookClass(classId, joinWaitlist);
    }

    @GetMapping("/my-bookings")
    public List<BookingService.BookingView> getMyBookings() {
        return bookingService.getMyBookings();
    }

    @PostMapping("/classes/{classId}/cancel")
    public BookingService.BookingView cancelBooking(
            @PathVariable Long classId) {

        return bookingService.cancelBooking(classId);
    }

    // Attendance

    @GetMapping("/classes/{classId}/bookings")
    public List<BookingService.BookingView> getClassBookings(
            @PathVariable Long classId) {

        return bookingService.getClassBookings(classId);
    }

    @PostMapping("/classes/{classId}/check-in/{bookingId}")
    public BookingService.BookingView checkIn(
            @PathVariable Long classId,
            @PathVariable Long bookingId) {

        return bookingService.checkIn(classId, bookingId);
    }

    // Coach availability

    @PostMapping("/availability")
    public BookingService.AvailabilityView addAvailability(
            @RequestBody AvailabilityRequest request) {

        return bookingService.addAvailability(
                request.startTime(),
                request.endTime());
    }

    @GetMapping("/availability")
    public List<BookingService.AvailabilityView> getAvailableSlots() {
        return bookingService.getAvailableSlots();
    }

    @GetMapping("/my-availability")
    public List<BookingService.AvailabilityView> getMyAvailability() {
        return bookingService.getMyAvailability();
    }

    @DeleteMapping("/availability/{slotId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeAvailability(
            @PathVariable Long slotId) {

        bookingService.removeAvailability(slotId);
    }

    // Individual consultations

    @PostMapping("/consultations/{slotId}")
    public BookingService.ConsultationView bookConsultation(
            @PathVariable Long slotId) {

        return bookingService.bookConsultation(slotId);
    }

    @GetMapping("/consultations")
    public List<BookingService.ConsultationView> getMyConsultations() {
        return bookingService.getMyConsultations();
    }

    @PutMapping("/consultations/{consultationId}/feedback")
    public BookingService.ConsultationView addFeedback(
            @PathVariable Long consultationId,
            @RequestBody FeedbackRequest request) {

        return bookingService.addFeedback(
                consultationId, request.feedback());
    }

    // Request models

    public record ClassRequest(
            String title,
            String description,
            LocalDateTime startTime,
            LocalDateTime endTime,
            int capacity) {}

    public record AvailabilityRequest(
            LocalDateTime startTime,
            LocalDateTime endTime) {}

    public record FeedbackRequest(
            String feedback) {}
}
