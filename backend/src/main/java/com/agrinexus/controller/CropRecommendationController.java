package com.agrinexus.controller;

import com.agrinexus.config.PageableUtils;
import com.agrinexus.dto.CropRecommendationRequest;
import com.agrinexus.dto.CropRecommendationResponse;
import com.agrinexus.dto.PagedResponse;
import com.agrinexus.entity.CropRecommendation;
import com.agrinexus.entity.User;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.CropRecommendationService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequestMapping("/api/recommendations")
public class CropRecommendationController {

    private static final Set<String> ALLOWED_SORTS = Set.of("id", "createdAt", "recommendedCrop", "confidenceScore");

    private final CropRecommendationService recommendationService;
    private final UserRepository userRepository;

    public CropRecommendationController(CropRecommendationService recommendationService, UserRepository userRepository) {
        this.recommendationService = recommendationService;
        this.userRepository = userRepository;
    }

    @PostMapping
    public ResponseEntity<CropRecommendationResponse> recommendCrop(Authentication authentication,
                                                                    @Valid @RequestBody CropRecommendationRequest request) {
        User user = getCurrentUser(authentication);
        CropRecommendationResponse response = recommendationService.processRecommendation(user, request);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<PagedResponse<CropRecommendation>> getHistory(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        User user = getCurrentUser(authentication);
        Pageable pageable = PageableUtils.createPageable(page, size, sort, "createdAt", ALLOWED_SORTS);
        Page<CropRecommendation> history = recommendationService.getRecommendations(user, pageable);
        return ResponseEntity.ok(PagedResponse.from(history));
    }

    private User getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalArgumentException("Unauthorized");
        }
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }
}