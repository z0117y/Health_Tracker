package com.healthtracker.api.service;

import com.healthtracker.api.model.User;
import com.healthtracker.api.model.booking.*;
import com.healthtracker.api.repository.booking.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class BookingService {

    private final WellnessClassRepository classRepository;
    private final ClassBookingRepository bookingRepository;
    private final CoachAvailabilityRepository availabilityRepository;
    private final ConsultationRepository consultationRepository;
    private final CurrentUser currentUser;

    @PersistenceContext
    private EntityManager entityManager;

    // 1. View available wellness classes

    public List<ClassView> getClasses() {

        currentUser.get();

        return classRepository
                .findByStartTimeAfterOrderByStartTimeAsc(
                        LocalDateTime.now())
                .stream()
                .map(this::classView)
                .toList();
    }

    // 2. Create a wellness class

    public ClassView createClass(
            String title,
            String description,
            LocalDateTime startTime,
            LocalDateTime endTime,
            int capacity) {

        User coach = requireRole("COACH");

        if (title == null || title.isBlank()
                || title.length() > 255) {
            throw error("Enter a valid class title");
        }

        if (description != null && description.length() > 255) {
            throw error("Description is too long");
        }

        if (capacity <= 0) {
            throw error("Capacity must be greater than zero");
        }

        validateTime(startTime, endTime);

        entityManager.lock(coach, LockModeType.PESSIMISTIC_WRITE);

        checkCoachSchedule(coach.getId(), startTime, endTime);

        WellnessClass wellnessClass = new WellnessClass();

        wellnessClass.setTitle(title.trim());
        wellnessClass.setDescription(description);
        wellnessClass.setStartTime(startTime);
        wellnessClass.setEndTime(endTime);
        wellnessClass.setCapacity(capacity);
        wellnessClass.setCoach(coach);

        return classView(classRepository.save(wellnessClass));
    }

    // 3. View classes belonging to the current coach

    public List<ClassView> getMyClasses() {

        User coach = requireRole("COACH");

        return classRepository.findByCoach_Id(coach.getId())
                .stream()
                .map(this::classView)
                .toList();
    }

    // 4. Book a class or join the waiting list

    public BookingView bookClass(
            Long classId, boolean joinWaitlist) {

        User member = requireRole("USER");

        WellnessClass wellnessClass =
                lockEntity(WellnessClass.class, classId);

        if (!wellnessClass.getStartTime()
                .isAfter(LocalDateTime.now())) {
            throw error("This class has already started");
        }

        ClassBooking booking = bookingRepository
                .findByMember_IdAndWellnessClass_Id(
                        member.getId(), classId)
                .orElseGet(ClassBooking::new);

        if (booking.getId() != null
                && !"CANCELLED".equals(booking.getStatus())) {
            throw error("You have already booked this class");
        }

        long confirmed = bookingRepository
                .countByWellnessClass_IdAndStatus(
                        classId, "CONFIRMED");

        if (confirmed >= wellnessClass.getCapacity()) {

            if (!joinWaitlist) {
                throw error("Class is full. Join the waiting list");
            }

            booking.setStatus("WAITLISTED");

        } else {
            booking.setStatus("CONFIRMED");
        }

        booking.setMember(member);
        booking.setWellnessClass(wellnessClass);
        booking.setBookedAt(LocalDateTime.now());
        booking.setCheckedIn(false);

        return bookingView(bookingRepository.save(booking));
    }

    // 5. View member's bookings

    public List<BookingView> getMyBookings() {

        User member = requireRole("USER");

        return bookingRepository
                .findByMember_Id(member.getId())
                .stream()
                .map(this::bookingView)
                .toList();
    }

    // 6. Cancel a booking and promote the waiting list

    public BookingView cancelBooking(Long classId) {

        User member = requireRole("USER");

        WellnessClass wellnessClass =
                lockEntity(WellnessClass.class, classId);

        ClassBooking booking = bookingRepository
                .findByMember_IdAndWellnessClass_Id(
                        member.getId(), classId)
                .orElseThrow(() -> error("Booking not found"));

        if ("CANCELLED".equals(booking.getStatus())) {
            throw error("Booking is already cancelled");
        }

        if (!wellnessClass.getStartTime()
                .isAfter(LocalDateTime.now())
                || booking.isCheckedIn()) {
            throw error("This booking cannot be cancelled");
        }

        boolean wasConfirmed =
                "CONFIRMED".equals(booking.getStatus());

        booking.setStatus("CANCELLED");

        bookingRepository.save(booking);

        if (wasConfirmed) {

            List<ClassBooking> waiting = bookingRepository
                    .findByWellnessClass_IdAndStatusOrderByBookedAtAscIdAsc(
                            classId, "WAITLISTED");

            for (ClassBooking next : waiting) {

                if (!next.getMember().isSuspended()
                        && "USER".equals(next.getMember().getRole())) {

                    next.setStatus("CONFIRMED");
                    bookingRepository.save(next);
                    break;
                }
            }
        }

        return bookingView(booking);
    }

    // 7. View class participants

    public List<BookingView> getClassBookings(Long classId) {

        User coach = requireRole("COACH");

        WellnessClass wellnessClass = classRepository
                .findById(classId)
                .orElseThrow(() -> error("Class not found"));

        requireCoachOwner(coach, wellnessClass.getCoach());

        return bookingRepository
                .findByWellnessClass_Id(classId)
                .stream()
                .map(this::bookingView)
                .toList();
    }

    // 8. Check in a member

    public BookingView checkIn(Long classId, Long bookingId) {

        User coach = requireRole("COACH");

        WellnessClass wellnessClass =
                lockEntity(WellnessClass.class, classId);

        requireCoachOwner(coach, wellnessClass.getCoach());

        ClassBooking booking = bookingRepository
                .findById(bookingId)
                .orElseThrow(() -> error("Booking not found"));

        if (!booking.getWellnessClass().getId().equals(classId)) {
            throw error("Booking does not belong to this class");
        }

        if (!"CONFIRMED".equals(booking.getStatus())) {
            throw error("Only confirmed members can check in");
        }

        if (booking.isCheckedIn()) {
            throw error("Member has already checked in");
        }

        LocalDateTime now = LocalDateTime.now();

        if (now.isBefore(wellnessClass.getStartTime().minusMinutes(30))
                || now.isAfter(wellnessClass.getEndTime())) {
            throw error("Check-in is not currently open");
        }

        booking.setCheckedIn(true);

        return bookingView(bookingRepository.save(booking));
    }

    // 9. Add coach availability

    public AvailabilityView addAvailability(
            LocalDateTime startTime,
            LocalDateTime endTime) {

        User coach = requireRole("COACH");

        validateTime(startTime, endTime);

        entityManager.lock(coach, LockModeType.PESSIMISTIC_WRITE);

        checkCoachSchedule(coach.getId(), startTime, endTime);

        CoachAvailability slot = new CoachAvailability();

        slot.setCoach(coach);
        slot.setStartTime(startTime);
        slot.setEndTime(endTime);

        return availabilityView(availabilityRepository.save(slot));
    }

    // 10. View available consultation slots

    public List<AvailabilityView> getAvailableSlots() {

        currentUser.get();

        return availabilityRepository.findAll()
                .stream()
                .filter(slot -> slot.getStartTime()
                        .isAfter(LocalDateTime.now()))
                .filter(slot -> !slot.getCoach().isSuspended())
                .filter(slot -> "COACH".equals(
                        slot.getCoach().getRole()))
                .filter(slot -> !consultationRepository
                        .existsByAvailability_Id(slot.getId()))
                .sorted(Comparator.comparing(
                        CoachAvailability::getStartTime))
                .map(this::availabilityView)
                .toList();
    }

    // 11. View coach's availability

    public List<AvailabilityView> getMyAvailability() {

        User coach = requireRole("COACH");

        return availabilityRepository
                .findByCoach_Id(coach.getId())
                .stream()
                .map(this::availabilityView)
                .toList();
    }

    // 12. Remove an unused availability slot

    public void removeAvailability(Long slotId) {

        User coach = requireRole("COACH");

        entityManager.lock(coach, LockModeType.PESSIMISTIC_WRITE);

        CoachAvailability slot =
                lockEntity(CoachAvailability.class, slotId);

        requireCoachOwner(coach, slot.getCoach());

        if (consultationRepository.existsByAvailability_Id(slotId)) {
            throw error("This slot already has a consultation");
        }

        availabilityRepository.delete(slot);
    }

    // 13. Book an individual consultation

    public ConsultationView bookConsultation(Long slotId) {

        User member = requireRole("USER");

        entityManager.lock(member, LockModeType.PESSIMISTIC_WRITE);

        CoachAvailability slot =
                lockEntity(CoachAvailability.class, slotId);

        if (!slot.getStartTime().isAfter(LocalDateTime.now())) {
            throw error("This slot has expired");
        }

        if (slot.getCoach().isSuspended()
                || !"COACH".equals(slot.getCoach().getRole())) {
            throw error("Coach is not available");
        }

        if (consultationRepository.existsByAvailability_Id(slotId)) {
            throw error("This slot is already booked");
        }

        for (Consultation existing :
                consultationRepository.findByMember_Id(member.getId())) {

            CoachAvailability other = existing.getAvailability();

            if (overlaps(
                    slot.getStartTime(),
                    slot.getEndTime(),
                    other.getStartTime(),
                    other.getEndTime())) {
                throw error("You already have a conflicting consultation");
            }
        }

        Consultation consultation = new Consultation();

        consultation.setMember(member);
        consultation.setAvailability(slot);
        consultation.setStatus("BOOKED");

        return consultationView(
                consultationRepository.save(consultation));
    }

    // 14. View consultations

    public List<ConsultationView> getMyConsultations() {

        User user = currentUser.get();

        List<Consultation> consultations;

        if ("COACH".equals(user.getRole())) {

            consultations = consultationRepository
                    .findByAvailability_Coach_Id(user.getId());

        } else if ("USER".equals(user.getRole())) {

            consultations = consultationRepository
                    .findByMember_Id(user.getId());

        } else {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Access denied");
        }

        return consultations.stream()
                .map(this::consultationView)
                .toList();
    }

    // 15. Record consultation feedback

    public ConsultationView addFeedback(
            Long consultationId, String feedback) {

        User coach = requireRole("COACH");

        Consultation consultation =
                lockEntity(Consultation.class, consultationId);

        requireCoachOwner(
                coach, consultation.getAvailability().getCoach());

        if (LocalDateTime.now().isBefore(
                consultation.getAvailability().getEndTime())) {
            throw error("Consultation has not finished");
        }

        if (feedback == null || feedback.isBlank()
                || feedback.length() > 1000) {
            throw error("Enter valid feedback");
        }

        consultation.setFeedback(feedback.trim());
        consultation.setStatus("COMPLETED");

        return consultationView(
                consultationRepository.save(consultation));
    }

    // Helper methods

    private User requireRole(String role) {

        User user = currentUser.get();

        if (!role.equals(user.getRole()) || user.isSuspended()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Access denied");
        }

        return user;
    }

    private void requireCoachOwner(User coach, User owner) {

        if (!coach.getId().equals(owner.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Access denied");
        }
    }

    private void validateTime(
            LocalDateTime start, LocalDateTime end) {

        if (start == null || end == null
                || !start.isAfter(LocalDateTime.now())
                || !end.isAfter(start)) {

            throw error("Invalid date or time");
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

    private void checkCoachSchedule(
            Long coachId,
            LocalDateTime start,
            LocalDateTime end) {

        for (CoachAvailability slot :
                availabilityRepository.findByCoach_Id(coachId)) {

            if (overlaps(start, end,
                    slot.getStartTime(), slot.getEndTime())) {
                throw error("Coach already has an overlapping slot");
            }
        }

        for (WellnessClass wellnessClass :
                classRepository.findByCoach_Id(coachId)) {

            if (overlaps(start, end,
                    wellnessClass.getStartTime(),
                    wellnessClass.getEndTime())) {
                throw error("Coach already has an overlapping class");
            }
        }
    }

    private <T> T lockEntity(Class<T> type, Long id) {

        T entity = entityManager.find(
                type, id, LockModeType.PESSIMISTIC_WRITE);

        if (entity == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Record not found");
        }

        return entity;
    }

    private ResponseStatusException error(String message) {

        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST, message);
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

    // Response models

    public record ClassView(
            Long id,
            String title,
            String description,
            LocalDateTime startTime,
            LocalDateTime endTime,
            int capacity,
            Long coachId,
            String coachName,
            long availableSpots) {}

    public record BookingView(
            Long id,
            Long classId,
            String classTitle,
            LocalDateTime startTime,
            LocalDateTime endTime,
            Long memberId,
            String memberName,
            String status,
            boolean checkedIn) {}

    public record AvailabilityView(
            Long id,
            Long coachId,
            String coachName,
            LocalDateTime startTime,
            LocalDateTime endTime,
            boolean booked) {}

    public record ConsultationView(
            Long id,
            Long memberId,
            String memberName,
            Long coachId,
            String coachName,
            LocalDateTime startTime,
            LocalDateTime endTime,
            String status,
            String feedback) {}

    private ClassView classView(WellnessClass c) {

        long confirmed = bookingRepository
                .countByWellnessClass_IdAndStatus(
                        c.getId(), "CONFIRMED");

        return new ClassView(
                c.getId(),
                c.getTitle(),
                c.getDescription(),
                c.getStartTime(),
                c.getEndTime(),
                c.getCapacity(),
                c.getCoach().getId(),
                displayName(c.getCoach()),
                Math.max(0, c.getCapacity() - confirmed));
    }

    private BookingView bookingView(ClassBooking b) {

        return new BookingView(
                b.getId(),
                b.getWellnessClass().getId(),
                b.getWellnessClass().getTitle(),
                b.getWellnessClass().getStartTime(),
                b.getWellnessClass().getEndTime(),
                b.getMember().getId(),
                displayName(b.getMember()),
                b.getStatus(),
                b.isCheckedIn());
    }

    private AvailabilityView availabilityView(CoachAvailability a) {

        return new AvailabilityView(
                a.getId(),
                a.getCoach().getId(),
                displayName(a.getCoach()),
                a.getStartTime(),
                a.getEndTime(),
                consultationRepository.existsByAvailability_Id(
                        a.getId()));
    }

    private ConsultationView consultationView(Consultation c) {

        CoachAvailability a = c.getAvailability();

        return new ConsultationView(
                c.getId(),
                c.getMember().getId(),
                displayName(c.getMember()),
                a.getCoach().getId(),
                displayName(a.getCoach()),
                a.getStartTime(),
                a.getEndTime(),
                c.getStatus(),
                c.getFeedback());
    }
}
