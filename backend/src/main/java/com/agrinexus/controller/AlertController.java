package com.agrinexus.controller;

import com.agrinexus.dto.AlertDtos.AlertDismissRequest;
import com.agrinexus.dto.AlertDtos.AlertsListResponse;
import com.agrinexus.dto.AlertDtos.DailyBriefResponse;
import com.agrinexus.entity.User;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.AlertService;
import com.agrinexus.service.LocalizationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
@Tag(name = "Alerts & Daily Brief", description = "Unified GREEN/YELLOW/RED farmer alerts and spoken daily briefing")
public class AlertController {

    private final AlertService alertService;
    private final UserRepository userRepository;
    private final LocalizationService localizationService;

    public AlertController(AlertService alertService,
                           UserRepository userRepository,
                           LocalizationService localizationService) {
        this.alertService = alertService;
        this.userRepository = userRepository;
        this.localizationService = localizationService;
    }

    @GetMapping("/alerts")
    @Operation(summary = "List unified prioritized farm alerts for the authenticated user")
    public ResponseEntity<AlertsListResponse> getAlerts(
            Authentication authentication,
            @RequestParam(required = false) String lang,
            @RequestParam(defaultValue = "false") boolean includeDismissed,
            HttpServletRequest request) {
        User user = getCurrentUser(authentication);
        String resolvedLang = localizationService.resolveLang(lang, request);
        return ResponseEntity.ok(alertService.getAlertsForUser(user, resolvedLang, includeDismissed));
    }

    @PostMapping("/alerts/dismiss")
    @Operation(summary = "Dismiss an alert key persistently for the current user")
    public ResponseEntity<Map<String, Object>> dismissAlert(
            Authentication authentication,
            @Valid @RequestBody AlertDismissRequest req) {
        User user = getCurrentUser(authentication);
        alertService.dismissAlert(user, req.getAlertKey());
        return ResponseEntity.ok(Map.of("dismissed", true, "alertKey", req.getAlertKey().trim()));
    }

    @GetMapping("/brief/today")
    @Operation(summary = "Generate today's spoken-ready summary brief across weather, spray, alerts, and schemes")
    public ResponseEntity<DailyBriefResponse> getDailyBrief(
            Authentication authentication,
            @RequestParam(required = false) Long farmId,
            @RequestParam(required = false) String lang,
            HttpServletRequest request) {
        User user = getCurrentUser(authentication);
        String resolvedLang = localizationService.resolveLang(lang, request);
        return ResponseEntity.ok(alertService.getDailyBrief(user, farmId, resolvedLang));
    }

    private User getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalArgumentException("Unauthorized");
        }
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }
}
