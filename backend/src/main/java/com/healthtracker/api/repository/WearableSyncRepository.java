package com.healthtracker.api.repository;

import com.healthtracker.api.model.WearableSync;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WearableSyncRepository extends JpaRepository<WearableSync, Long> {
    List<WearableSync> findTop20ByUserIdOrderByIdDesc(Long userId);
}
