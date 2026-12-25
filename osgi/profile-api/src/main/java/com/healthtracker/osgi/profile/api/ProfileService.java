package com.healthtracker.osgi.profile.api;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

// OSGi service: body profile, measurements and overview. Always works for the logged-in user.
public interface ProfileService {

    // UC1.3 Manage Biometric Profile (empty until the member fills it in)
    Optional<Biometrics> getMyBiometrics();

    Biometrics saveMyBiometrics(double heightCm, double weightKg, LocalDate birthDate,
                                Gender gender, ActivityLevel activityLevel);

    // UC1.4 Track Body Measurements: oldest first, one per date
    List<Measurement> getMyMeasurements();

    Optional<WeightProgress> getMyProgress();

    // Saving the same date again replaces that day's values
    void saveMeasurement(Measurement measurement);

    void deleteMeasurement(LocalDate day);

    // UC1.5 View Role-Aware Overview
    ProfileOverview getMyOverview();

    // The coach assigned to this member, or an admin
    ProfileOverview getMemberOverview(long memberId);
}
