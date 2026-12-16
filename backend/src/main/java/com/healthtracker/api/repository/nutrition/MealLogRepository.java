package com.healthtracker.api.repository.nutrition;

import com.healthtracker.api.model.nutrition.MealLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface MealLogRepository extends JpaRepository<MealLog, Long> {
    // Everything a user ate on one day (UC4.4)
    List<MealLog> findByUserIdAndLogDate(Long userId, LocalDate date);

    // Everything in a date range, for the weekly summary (UC4.7)
    List<MealLog> findByUserIdAndLogDateBetween(Long userId, LocalDate from, LocalDate to);

    // Used before deleting a food: a food that was already eaten cannot be deleted
    boolean existsByFoodId(Long foodId);
}
