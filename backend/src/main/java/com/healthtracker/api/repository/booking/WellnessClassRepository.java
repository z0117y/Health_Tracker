package com.healthtracker.api.repository.booking;

import com.healthtracker.api.model.booking.WellnessClass;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface WellnessClassRepository
        extends JpaRepository<WellnessClass, Long> {

    List<WellnessClass> findByStartTimeAfterOrderByStartTimeAsc(
            LocalDateTime time
    );

    List<WellnessClass> findByCoach_Id(Long coachId);
}
