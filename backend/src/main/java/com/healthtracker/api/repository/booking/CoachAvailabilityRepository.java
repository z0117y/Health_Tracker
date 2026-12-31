package com.healthtracker.api.repository.booking;

import com.healthtracker.api.model.booking.CoachAvailability;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CoachAvailabilityRepository
        extends JpaRepository<CoachAvailability, Long> {

    List<CoachAvailability> findByCoach_Id(Long coachId);
}
