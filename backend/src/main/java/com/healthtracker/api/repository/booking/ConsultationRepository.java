package com.healthtracker.api.repository.booking;

import com.healthtracker.api.model.booking.Consultation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ConsultationRepository
        extends JpaRepository<Consultation, Long> {

    List<Consultation> findByMember_Id(Long memberId);

    List<Consultation> findByAvailability_Coach_Id(Long coachId);

    boolean existsByAvailability_Id(Long availabilityId);
}
