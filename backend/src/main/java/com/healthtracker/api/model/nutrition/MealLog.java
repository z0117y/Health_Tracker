package com.healthtracker.api.model.nutrition;

import com.healthtracker.api.model.User;
import com.healthtracker.api.nutrition.logic.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDate;

// One food a member ate (UC4.4).
// The nutrition numbers are copied in when the meal is logged, so the history
// stays correct even if an admin later edits the food.
@Data
@Entity
@Table(name = "meal_logs")
public class MealLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore // never send the user (and password hash) back in JSON
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne
    @JoinColumn(name = "food_id", nullable = false)
    private Food food;

    @Enumerated(EnumType.STRING)
    private MealType mealType;

    private double servings = 1;   // 1.5 means one and a half servings
    private LocalDate logDate;

    // = food value x servings
    private double calories;
    private double protein;
    private double carbs;
    private double fat;
}
