package com.healthtracker.api.repository;

import com.healthtracker.api.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);

    Optional<User> findFirstByEmailIgnoreCaseOrderById(String email);

    // For an email that someone typed: capital letters do not matter.
    // The exact match comes first, because older versions let Ali@ register next to ali@.
    default Optional<User> findByTypedEmail(String email) {
        return findByEmail(email).or(() -> findFirstByEmailIgnoreCaseOrderById(email));
    }

    // The members assigned to a coach
    List<User> findByCoachIdOrderById(Long coachId);
}
