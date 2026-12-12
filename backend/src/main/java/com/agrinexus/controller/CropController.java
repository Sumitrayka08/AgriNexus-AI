package com.agrinexus.controller;

import com.agrinexus.config.PageableUtils;
import com.agrinexus.dto.CropRequest;
import com.agrinexus.dto.PagedResponse;
import com.agrinexus.entity.Crop;
import com.agrinexus.entity.User;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.CropService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/crops")
public class CropController {

    private static final Set<String> ALLOWED_SORTS = Set.of("id", "cropName", "season", "status", "createdAt", "sowingDate");

    private final CropService cropService;
    private final UserRepository userRepository;

    public CropController(CropService cropService, UserRepository userRepository) {
        this.cropService = cropService;
        this.userRepository = userRepository;
    }

    @PostMapping
    public ResponseEntity<?> addCrop(Authentication authentication,
                                     @RequestParam(required = false) Long farmId,
                                     @Valid @RequestBody CropRequest request) {
        User user = getCurrentUser(authentication);
        Long targetFarmId = request.resolveFarmId(farmId);
        if (targetFarmId == null) {
            throw new IllegalArgumentException("farmId parameter or farm object with id is required");
        }

        Crop crop = toEntity(request);
        Crop savedCrop = cropService.addCrop(user, targetFarmId, crop);
        return ResponseEntity.ok(savedCrop);
    }

    @GetMapping
    public ResponseEntity<PagedResponse<Crop>> getCrops(
            Authentication authentication,
            @RequestParam(required = false) Long farmId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        User user = getCurrentUser(authentication);
        Pageable pageable = PageableUtils.createPageable(page, size, sort, "createdAt", ALLOWED_SORTS);
        Page<Crop> crops = (farmId != null)
                ? cropService.getCropsByFarm(farmId, user, pageable)
                : cropService.getCropsByUser(user, pageable);
        return ResponseEntity.ok(PagedResponse.from(crops));
    }

    @GetMapping("/farm/{farmId}")
    public ResponseEntity<PagedResponse<Crop>> getCropsByFarmId(
            Authentication authentication,
            @PathVariable Long farmId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        User user = getCurrentUser(authentication);
        Pageable pageable = PageableUtils.createPageable(page, size, sort, "createdAt", ALLOWED_SORTS);
        Page<Crop> crops = cropService.getCropsByFarm(farmId, user, pageable);
        return ResponseEntity.ok(PagedResponse.from(crops));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getCrop(Authentication authentication, @PathVariable Long id) {
        User user = getCurrentUser(authentication);
        Crop crop = cropService.getCropByIdAndUser(id, user);
        return ResponseEntity.ok(crop);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateCrop(Authentication authentication, @PathVariable Long id,
                                        @Valid @RequestBody CropRequest request) {
        User user = getCurrentUser(authentication);
        Crop updatedCrop = cropService.updateCrop(id, user, toEntity(request));
        return ResponseEntity.ok(updatedCrop);
    }

    private Crop toEntity(CropRequest request) {
        Crop crop = new Crop();
        crop.setCropName(request.getCropName());
        crop.setVariety(request.getVariety());
        crop.setSeason(request.getSeason());
        crop.setSowingDate(request.getSowingDate());
        crop.setExpectedHarvestDate(request.getExpectedHarvestDate());
        crop.setStatus(request.getStatus());
        crop.setNotes(request.getNotes());
        return crop;
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteCrop(Authentication authentication, @PathVariable Long id) {
        User user = getCurrentUser(authentication);
        cropService.deleteCrop(id, user);
        return ResponseEntity.ok(Map.of("message", "Crop deleted successfully", "id", id));
    }

    private User getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalArgumentException("Unauthorized");
        }
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }
}