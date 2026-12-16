package com.healthtracker.osgi.nutrition.api;

import java.time.LocalDate;
import java.util.List;

// UC4.7: daily average over a date range compared with targets.
public record ComplianceSummary(long userId, LocalDate from, LocalDate to, int days,
                                Macros dailyAverage, Macros target, List<MacroGap> gaps) {
}
