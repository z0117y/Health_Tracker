package com.healthtracker.api.repository;

import com.healthtracker.api.model.HealthRecord;
import com.healthtracker.api.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface HealthRecordRepository extends JpaRepository<HealthRecord, Long> {
    List<HealthRecord> findByUserOrderByDateDescIdDesc(User user);

    Optional<HealthRecord> findFirstByUserAndDateGreaterThanEqualAndDateLessThanOrderByDateDescIdDesc(
            User user, LocalDateTime from, LocalDateTime before);
}
