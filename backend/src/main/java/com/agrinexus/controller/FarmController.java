package com.agrinexus.controller;

import com.agrinexus.config.PageableUtils;
import com.agrinexus.dto.FarmRequest;
import com.agrinexus.dto.PagedResponse;
import com.agrinexus.entity.Farm;
import com.agrinexus.entity.User;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.FarmService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/farms")
public class FarmController {

    private static final Set<String> ALLOWED_SORTS = Set.of("id", "farmName", "location", "area", "soilType");

    private final FarmService farmService;
    private final UserRepository userRepository;

    public FarmController(FarmService farmService, UserRepository userRepository) {
        this.farmService = farmService;
        this.userRepository = userRepository;
    }

    @PostMapping
    public ResponseEntity<?> addFarm(Authentication authentication, @Valid @RequestBody FarmRequest request) {
        User user = getCurrentUser(authentication);
        Farm farm = new Farm();
        farm.setFarmName(request.getFarmName());
        farm.setLocation(request.getLocation());
        farm.setArea(request.getArea());
        farm.setSoilType(request.getSoilType());
        farm.setIrrigationMethod(request.getIrrigationMethod());
        farm.setLatitude(request.getLatitude());
        farm.setLongitude(request.getLongitude());
        Farm savedFarm = farmService.addFarm(user, farm);
        return ResponseEntity.ok(savedFarm);
    }

    @GetMapping
    public ResponseEntity<PagedResponse<Farm>> getMyFarms(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        User user = getCurrentUser(authentication);
        Pageable pageable = PageableUtils.createPageable(page, size, sort, "id", ALLOWED_SORTS);
        Page<Farm> farms = farmService.getFarmsByUser(user, pageable);
        return ResponseEntity.ok(PagedResponse.from(farms));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getFarm(Authentication authentication, @PathVariable Long id) {
        User user = getCurrentUser(authentication);
        Farm farm = farmService.getFarmByIdAndUser(id, user);
        return ResponseEntity.ok(farm);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateFarm(Authentication authentication, @PathVariable Long id,
                                        @Valid @RequestBody FarmRequest request) {
        User user = getCurrentUser(authentication);
        Farm farm = new Farm();
        farm.setFarmName(request.getFarmName());
        farm.setLocation(request.getLocation());
        farm.setArea(request.getArea());
        farm.setSoilType(request.getSoilType());
        farm.setIrrigationMethod(request.getIrrigationMethod());
        farm.setLatitude(request.getLatitude());
        farm.setLongitude(request.getLongitude());
        Farm updatedFarm = farmService.updateFarm(id, user, farm);
        return ResponseEntity.ok(updatedFarm);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteFarm(Authentication authentication, @PathVariable Long id) {
        User user = getCurrentUser(authentication);
        farmService.deleteFarm(id, user);
        return ResponseEntity.ok(Map.of("message", "Farm deleted successfully", "id", id));
    }

    private User getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalArgumentException("Unauthorized");
        }
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }
}