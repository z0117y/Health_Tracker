package com.healthtracker.api.model.booking;

import com.healthtracker.api.model.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "consultations")
public class Consultation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "member_id")
    private User member;

    @OneToOne(optional = false)
    @JoinColumn(name = "availability_id", unique = true)
    private CoachAvailability availability;

    @Column(nullable = false)
    private String status = "BOOKED";

    @Column(length = 1000)
    private String feedback;
}
