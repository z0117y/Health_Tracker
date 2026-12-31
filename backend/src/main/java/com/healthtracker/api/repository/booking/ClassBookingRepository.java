package com.healthtracker.api.repository.booking;

import com.healthtracker.api.model.booking.ClassBooking;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ClassBookingRepository
        extends JpaRepository<ClassBooking, Long> {

    List<ClassBooking> findByMember_Id(Long memberId);

    List<ClassBooking> findByWellnessClass_Id(Long classId);

    Optional<ClassBooking> findByMember_IdAndWellnessClass_Id(
            Long memberId, Long classId
    );

    long countByWellnessClass_IdAndStatus(
            Long classId, String status
    );

    List<ClassBooking>
    findByWellnessClass_IdAndStatusOrderByBookedAtAscIdAsc(
            Long classId, String status
    );
}
