package com.healthtracker.api.model.nutrition;

import com.healthtracker.api.model.User;
import com.healthtracker.api.nutrition.logic.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;

// A member's diet settings and daily targets (UC4.3). One profile per user.
@Data
@Entity
@Table(name = "diet_profiles")
public class DietProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore // never send the user (and password hash) back in JSON
    @OneToOne
    @JoinColumn(name = "user_id", unique = true, nullable = false)
    private User user;

    // Comma separated, e.g. "PEANUT,SHELLFISH". Same names as Food.allergens.
    private String allergies = "";

    @Enumerated(EnumType.STRING)
    private DietType dietType = DietType.NONE;

    private int targetCalories = 2000;  // kcal per day
    private int targetProtein = 100;    // grams per day
    private int targetCarbs = 250;      // grams per day
    private int targetFat = 65;         // grams per day
}
