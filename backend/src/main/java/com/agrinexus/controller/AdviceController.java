package com.agrinexus.controller;

import com.agrinexus.dto.SprayWindowResponse;
import com.agrinexus.entity.User;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.LocalizationService;
import com.agrinexus.service.SprayWindowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/advice")
@Tag(name = "Farm Timing Advice", description = "Weather-based spray timing heuristics (no chemical prescriptions)")
public class AdviceController {

    private final SprayWindowService sprayWindowService;
    private final UserRepository userRepository;
    private final LocalizationService localizationService;

    public AdviceController(SprayWindowService sprayWindowService,
                            UserRepository userRepository,
                            LocalizationService localizationService) {
        this.sprayWindowService = sprayWindowService;
        this.userRepository = userRepository;
        this.localizationService = localizationService;
    }

    @GetMapping("/spray-window")
    @Operation(summary = "Get 72-hour GREEN/YELLOW/RED spray timing windows for a farmer's farm")
    public ResponseEntity<SprayWindowResponse> getSprayWindow(
            Authentication authentication,
            @RequestParam(required = false) Long farmId,
            @RequestParam(required = false) String crop,
            @RequestParam(required = false) String lang,
            HttpServletRequest request) {
        User user = getCurrentUser(authentication);
        String resolvedLang = localizationService.resolveLang(lang, request);
        return ResponseEntity.ok(sprayWindowService.getSprayWindowForUser(user, farmId, crop, resolvedLang));
    }

    private User getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalArgumentException("Unauthorized");
        }
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }
}
