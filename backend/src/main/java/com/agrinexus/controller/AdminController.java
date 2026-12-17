package com.agrinexus.controller;

import com.agrinexus.config.PageableUtils;
import com.agrinexus.dto.PagedResponse;
import com.agrinexus.dto.RoleUpdateRequest;
import com.agrinexus.entity.Role;
import com.agrinexus.entity.User;
import com.agrinexus.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private static final Set<String> ALLOWED_SORTS = Set.of("id", "name", "email", "role", "createdAt");

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/users")
    public ResponseEntity<PagedResponse<User>> getAllUsers(
            @RequestParam(required = false) String role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        Pageable pageable = PageableUtils.createPageable(page, size, sort, "id", ALLOWED_SORTS);
        Page<User> users;
        if (role != null && !role.trim().isEmpty()) {
            Role userRole = Role.valueOf(role.trim().toUpperCase());
            users = adminService.getUsersByRole(userRole, pageable);
        } else {
            users = adminService.getAllUsers(pageable);
        }
        return ResponseEntity.ok(PagedResponse.from(users));
    }

    @Operation(
            summary = "Update user role",
            description = "Assigns FARMER, EXPERT, or ADMIN role to a user account (ADMIN only). Guards prevent self-demotion or removing the last remaining ADMIN."
    )
    @PutMapping("/users/{id}/role")
    public ResponseEntity<?> updateUserRole(
            @PathVariable Long id,
            @Valid @RequestBody RoleUpdateRequest request,
            Authentication authentication) {
        Role newRole = Role.valueOf(request.getRole().trim().toUpperCase());
        String actorEmail = authentication != null ? authentication.getName() : null;
        User updatedUser = adminService.updateUserRole(id, newRole, actorEmail);
        return ResponseEntity.ok(updatedUser);
    }

    @GetMapping("/analytics")
    public ResponseEntity<Map<String, Object>> getAnalytics() {
        return ResponseEntity.ok(adminService.getAnalytics());
    }

    @Operation(
            summary = "Get model feedback and offline evaluation report",
            description = "Returns user feedback agreement metrics from scan_feedback and the latest offline evaluate.py JSON report if present (ADMIN only)."
    )
    @GetMapping("/model-evaluation")
    public ResponseEntity<Map<String, Object>> getModelEvaluation() {
        return ResponseEntity.ok(adminService.getModelEvaluationReport());
    }
}

