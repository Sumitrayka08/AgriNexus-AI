package com.agrinexus.controller;

import com.agrinexus.entity.User;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.EquipmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/moderation")
@Tag(name = "Admin Marketplace Moderation", description = "Review flagged listings, hide/remove listings, and ban abusive marketplace accounts")
public class AdminModerationController {

    private final EquipmentService equipmentService;
    private final UserRepository userRepository;

    public AdminModerationController(EquipmentService equipmentService, UserRepository userRepository) {
        this.equipmentService = equipmentService;
        this.userRepository = userRepository;
    }

    @GetMapping("/reports")
    @Operation(summary = "List reported marketplace equipment listings")
    public ResponseEntity<List<Map<String, Object>>> listReports() {
        return ResponseEntity.ok(equipmentService.listModerationReports());
    }

    @PostMapping("/equipment/{id}")
    @Operation(summary = "Moderate equipment listing visibility (ACTIVE, HIDDEN, REMOVED)")
    public ResponseEntity<Map<String, Object>> moderateListing(
            Authentication authentication,
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        User admin = getCurrentUser(authentication);
        String status = body.getOrDefault("status", "HIDDEN");
        String note = body.get("adminNote");
        return ResponseEntity.ok(equipmentService.moderateListing(admin, id, status, note));
    }

    @PostMapping("/ban/{userId}")
    @Operation(summary = "Ban a user from marketplace actions")
    public ResponseEntity<Map<String, Object>> banUser(
            Authentication authentication,
            @PathVariable Long userId,
            @RequestBody(required = false) Map<String, String> body) {
        User admin = getCurrentUser(authentication);
        String reason = body != null ? body.get("reason") : null;
        return ResponseEntity.ok(equipmentService.banUser(admin, userId, reason));
    }

    @PostMapping("/unban/{userId}")
    @Operation(summary = "Remove a marketplace ban for a user")
    public ResponseEntity<Map<String, Object>> unbanUser(@PathVariable Long userId) {
        return ResponseEntity.ok(equipmentService.unbanUser(userId));
    }

    private User getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalArgumentException("Unauthorized");
        }
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }
}
