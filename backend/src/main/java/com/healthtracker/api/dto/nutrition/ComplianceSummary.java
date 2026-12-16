package com.healthtracker.api.dto.nutrition;

import com.healthtracker.api.nutrition.logic.MacroGap;
import com.healthtracker.api.nutrition.logic.Macros;

import java.time.LocalDate;
import java.util.List;

// UC4.7: average per day over a date range, compared with the daily targets.
public record ComplianceSummary(Long userId, LocalDate from, LocalDate to, int days,
                                Macros dailyAverage, Macros target, List<MacroGap> gaps) {
}
