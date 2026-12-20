package com.agrinexus.controller;

import com.agrinexus.dto.PhaseIDtos.*;
import com.agrinexus.entity.User;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.HarvestPoolService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/pools")
@Tag(name = "Shared Harvest Pooling", description = "Shared market transport pools with ±3-day matching and proportional INR cost split")
public class HarvestPoolController {

    private final HarvestPoolService poolService;
    private final UserRepository userRepository;

    public HarvestPoolController(HarvestPoolService poolService, UserRepository userRepository) {
        this.poolService = poolService;
        this.userRepository = userRepository;
    }

    @GetMapping
    @Operation(summary = "Find matching shared harvest transport pools (district, market, ±3 days)")
    public ResponseEntity<List<HarvestPoolDto>> search(
            @RequestParam(required = false) String district,
            @RequestParam(required = false) String market,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(poolService.searchMatchingPools(district, market, date));
    }

    @PostMapping
    @Operation(summary = "Create a new shared harvest transport pool")
    public ResponseEntity<HarvestPoolDto> create(
            Authentication authentication,
            @Valid @RequestBody HarvestPoolCreateRequest req) {
        return ResponseEntity.ok(poolService.createPool(getCurrentUser(authentication), req));
    }

    @PostMapping("/{id}/join")
    @Operation(summary = "Join a harvest pool and recompute proportional transport cost shares")
    public ResponseEntity<HarvestPoolDto> join(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody PoolJoinRequest req) {
        return ResponseEntity.ok(poolService.joinPool(getCurrentUser(authentication), id, req.getWeightKg()));
    }

    private User getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalArgumentException("Unauthorized");
        }
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }
}
