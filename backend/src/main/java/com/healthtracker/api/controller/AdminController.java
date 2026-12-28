package com.healthtracker.api.controller;

import com.healthtracker.api.dto.account.CoachRequest;
import com.healthtracker.api.dto.account.RoleRequest;
import com.healthtracker.api.dto.account.UserView;
import com.healthtracker.api.model.AuditAction;
import com.healthtracker.api.model.AuditLog;
import com.healthtracker.api.service.AdminService;
import com.healthtracker.api.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class AdminController {
    
    private final AdminService adminService;
    private final AuditService auditService;
    
    @GetMapping("/users")
    public List<UserView> getAllUsers() {
        return adminService.getAllUsers();
    }

    // UC1.6 Manage Roles and Coach Assignment
    @PutMapping("/users/{id}/role")
    public UserView setRole(@PathVariable Long id, @RequestBody RoleRequest request) {
        return adminService.setRole(id, request.role());
    }

    @PutMapping("/users/{id}/coach")
    public UserView assignCoach(@PathVariable Long id, @RequestBody CoachRequest request) {
        return adminService.assignCoach(id, request.coachId());
    }

    // UC1.7 Suspend or Reactivate Account (replaces the old permanent delete)
    @PutMapping("/users/{id}/suspend")
    public UserView suspend(@PathVariable Long id) {
        return adminService.suspend(id);
    }

    @PutMapping("/users/{id}/reactivate")
    public UserView reactivate(@PathVariable Long id) {
        return adminService.reactivate(id);
    }

    // UC1.8 View Audit Log
    @GetMapping("/audit")
    public List<AuditLog> getAuditLog(@RequestParam(required = false) String email,
                                      @RequestParam(required = false) AuditAction action) {
        return auditService.search(email, action);
    }
}
