package com.healthtracker.api.service;

import com.healthtracker.api.dto.account.UserView;
import com.healthtracker.api.model.AuditAction;
import com.healthtracker.api.model.User;
import com.healthtracker.api.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;

// UC1.6 Manage Roles and Coach Assignment, UC1.7 Suspend or Reactivate Account.
// SecurityConfig only lets an ADMIN reach these.
@Service
@RequiredArgsConstructor
public class AdminService {
    private static final Set<String> ROLES = Set.of("USER", "COACH", "ADMIN");

    private final UserRepository userRepository;
    private final AuditService auditService;
    private final CurrentUser currentUser;

    public List<UserView> getAllUsers() {
        return userRepository.findAll(Sort.by("id")).stream().map(UserView::of).toList();
    }

    @Transactional
    public UserView suspend(Long id) {
        User user = findNonAdmin(id);
        user.setStatus("suspended");
        record(AuditAction.ACCOUNT_SUSPENDED, user, "Account suspended");
        return UserView.of(user);
    }

    @Transactional
    public UserView reactivate(Long id) {
        User user = findNonAdmin(id);
        user.setStatus("active");
        record(AuditAction.ACCOUNT_REACTIVATED, user, "Account reactivated");
        return UserView.of(user);
    }

    @Transactional
    public UserView setRole(Long id, String role) {
        if (role == null || !ROLES.contains(role)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Role must be USER, COACH or ADMIN");
        }
        User user = findNonAdmin(id);
        String oldRole = user.getRole();
        if (role.equals(oldRole)) {
            return UserView.of(user);
        }
        if ("ADMIN".equals(role) && user.isSuspended()) { // admins cannot be reactivated later
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reactivate this account before making it an admin");
        }
        // Only members have a coach, and only coaches have members
        user.setCoach(null);
        userRepository.findByCoachIdOrderById(id).forEach(member -> member.setCoach(null));
        user.setRole(role);
        record(AuditAction.ROLE_CHANGED, user, oldRole + " to " + role);
        return UserView.of(user);
    }

    @Transactional
    public UserView assignCoach(Long memberId, Long coachId) {
        User member = find(memberId);
        if (!"USER".equals(member.getRole())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only a member can have a coach");
        }
        if (coachId == null) {
            member.setCoach(null);
            record(AuditAction.COACH_REMOVED, member, "Coach removed");
            return UserView.of(member);
        }
        User coach = find(coachId);
        if (!"COACH".equals(coach.getRole()) || coach.isSuspended()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please choose an active coach");
        }
        member.setCoach(coach);
        record(AuditAction.COACH_ASSIGNED, member, "Coach: " + coach.getEmail());
        return UserView.of(member);
    }

    private User find(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private User findNonAdmin(Long id) {
        User user = find(id);
        if ("ADMIN".equals(user.getRole())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Admin accounts cannot be changed");
        }
        return user;
    }

    private void record(AuditAction action, User user, String detail) {
        auditService.record(action, currentUser.get().getEmail(), user.getEmail(), detail);
    }
}
