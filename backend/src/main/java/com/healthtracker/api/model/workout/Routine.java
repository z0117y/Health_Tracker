package com.healthtracker.api.model.workout;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.healthtracker.api.model.User;
import com.healthtracker.api.workout.logic.*;
import jakarta.persistence.*;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

// A weekly workout routine (UC3.2)
@Data
@Entity
@Table(name = "routines")
public class Routine {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore // never send the user (and password hash) back in JSON
    @ManyToOne
    @JoinColumn(name = "user_id") // null = starter routine
    private User user;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FitnessGoal goal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Difficulty difficulty;

    // Comma separated, e.g. "SATURDAY,SUNDAY"
    @Column(nullable = false)
    private String restDays;

    // The coach who assigned it (UC3.4). null = the member made it.
    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "assigned_by")
    private User assignedBy;

    // The coach's routine this one was copied from (UC3.4). null = not a copy.
    private Long sourceRoutineId;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "routine_id", nullable = false)
    @OrderBy("id")
    private List<RoutineItem> items = new ArrayList<>();

    // Sent as "coachName" in the JSON, instead of the whole coach
    public String getCoachName() {
        return assignedBy == null ? null : assignedBy.fullName();
    }
}
