package com.healthtracker.api.model.profile;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.healthtracker.api.model.User;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDate;

// One line of the measurement history (UC1.4). At most one per user per day.
@Data
@Entity
@Table(name = "body_measurements", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "measured_on"}))
public class BodyMeasurement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "measured_on", nullable = false)
    private LocalDate measuredOn;

    private double weightKg;
    private Double waistCm;     // optional
    private Double bodyFatPct;  // optional
}
