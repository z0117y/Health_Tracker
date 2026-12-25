package com.healthtracker.api.model.profile;

import com.healthtracker.api.model.User;
import com.healthtracker.api.profile.logic.ActivityLevel;
import com.healthtracker.api.profile.logic.Gender;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDate;

// A member's body details (UC1.3). One per user.
// The weight is not here: it is the latest BodyMeasurement, so there is only one current weight.
@Data
@Entity
@Table(name = "biometric_profiles")
public class BiometricProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "user_id", unique = true, nullable = false)
    private User user;

    private double heightCm;
    private LocalDate birthDate; // the age is worked out from this, so it stays correct every year

    @Enumerated(EnumType.STRING)
    private Gender gender;

    @Enumerated(EnumType.STRING)
    private ActivityLevel activityLevel;
}
