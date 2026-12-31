package com.healthtracker.api.model.booking;

import com.healthtracker.api.model.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "class_bookings",
       uniqueConstraints = @UniqueConstraint(
           columnNames = {"member_id", "class_id"}
       ))
public class ClassBooking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "member_id")
    private User member;

    @ManyToOne(optional = false)
    @JoinColumn(name = "class_id")
    private WellnessClass wellnessClass;

    @Column(nullable = false)
    private String status = "CONFIRMED";

    @Column(nullable = false)
    private LocalDateTime bookedAt = LocalDateTime.now();

    private boolean checkedIn = false;
}
