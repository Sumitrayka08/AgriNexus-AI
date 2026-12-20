package com.agrinexus.controller;

import com.agrinexus.entity.FarmerProfile;
import com.agrinexus.entity.User;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.FarmerProfileService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/farmer")
public class FarmerProfileController {

    private final FarmerProfileService farmerProfileService;
    private final UserRepository userRepository;

    public FarmerProfileController(FarmerProfileService farmerProfileService, UserRepository userRepository) {
        this.farmerProfileService = farmerProfileService;
        this.userRepository = userRepository;
    }

    @GetMapping("/profile")
    public ResponseEntity<?> getProfile(Authentication authentication) {
        User user = getCurrentUser(authentication);
        FarmerProfile profile = farmerProfileService.getProfile(user);

        Map<String, Object> response = new HashMap<>();
        response.put("id", profile.getId());
        response.put("userId", user.getId());
        response.put("name", user.getName());
        response.put("email", user.getEmail());
        response.put("role", user.getRole().name());
        response.put("phone", profile.getPhone() != null ? profile.getPhone() : user.getPhone());
        response.put("address", profile.getAddress());
        response.put("state", profile.getState());
        response.put("district", profile.getDistrict());
        response.put("village", profile.getVillage());
        response.put("landArea", profile.getLandArea());
        response.put("preferredLanguage", profile.getPreferredLanguage());
        response.put("lowLiteracyMode", profile.getLowLiteracyMode());
        response.put("location", profile.getLocation());
        response.put("landSize", profile.getLandSize());
        response.put("soilType", profile.getSoilType());
        response.put("preferredCrops", profile.getPreferredCrops());

        return ResponseEntity.ok(response);
    }

    @PutMapping("/profile")
    public ResponseEntity<?> updateProfile(Authentication authentication, @Valid @RequestBody FarmerProfileRequest request) {
        User user = getCurrentUser(authentication);

        FarmerProfile profile = farmerProfileService.updateProfile(
                user,
                request.getPhone(),
                request.getAddress(),
                request.getState(),
                request.getDistrict(),
                request.getVillage(),
                request.getLandArea(),
                request.getPreferredLanguage(),
                request.getLocation(),
                request.getLandSize(),
                request.getSoilType(),
                request.getPreferredCrops()
        );

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Profile updated successfully");
        response.put("id", profile.getId());
        response.put("phone", profile.getPhone());
        response.put("address", profile.getAddress());
        response.put("state", profile.getState());
        response.put("district", profile.getDistrict());
        response.put("village", profile.getVillage());
        response.put("landArea", profile.getLandArea());
        response.put("preferredLanguage", profile.getPreferredLanguage());
        response.put("lowLiteracyMode", profile.getLowLiteracyMode());

        return ResponseEntity.ok(response);
    }

    @PatchMapping("/preferences")
    public ResponseEntity<?> updatePreferences(Authentication authentication,
                                               @Valid @RequestBody FarmerPreferencesRequest request) {
        User user = getCurrentUser(authentication);
        FarmerProfile profile = farmerProfileService.updatePreferences(
                user,
                request.getLowLiteracyMode(),
                request.getPreferredLanguage()
        );
        Map<String, Object> response = new HashMap<>();
        response.put("lowLiteracyMode", profile.getLowLiteracyMode());
        response.put("preferredLanguage", profile.getPreferredLanguage());
        return ResponseEntity.ok(response);
    }

    private User getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalArgumentException("Unauthorized");
        }
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }

    public static class FarmerProfileRequest {
        @Size(max = 30, message = "Phone must be at most 30 characters")
        private String phone;

        @Size(max = 255, message = "Address must be at most 255 characters")
        private String address;

        @Size(max = 100, message = "State must be at most 100 characters")
        private String state;

        @Size(max = 100, message = "District must be at most 100 characters")
        private String district;

        @Size(max = 100, message = "Village must be at most 100 characters")
        private String village;

        @DecimalMin(value = "0.0", message = "Land area must be non-negative")
        private Double landArea;

        @Size(max = 20, message = "Preferred language must be at most 20 characters")
        private String preferredLanguage;

        @Size(max = 255, message = "Location must be at most 255 characters")
        private String location;

        @Size(max = 100, message = "Land size must be at most 100 characters")
        private String landSize;

        @Size(max = 100, message = "Soil type must be at most 100 characters")
        private String soilType;

        @Size(max = 255, message = "Preferred crops must be at most 255 characters")
        private String preferredCrops;

        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }

        public String getAddress() { return address; }
        public void setAddress(String address) { this.address = address; }

        public String getState() { return state; }
        public void setState(String state) { this.state = state; }

        public String getDistrict() { return district; }
        public void setDistrict(String district) { this.district = district; }

        public String getVillage() { return village; }
        public void setVillage(String village) { this.village = village; }

        public Double getLandArea() { return landArea; }
        public void setLandArea(Double landArea) { this.landArea = landArea; }

        public String getPreferredLanguage() { return preferredLanguage; }
        public void setPreferredLanguage(String preferredLanguage) { this.preferredLanguage = preferredLanguage; }

        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }

        public String getLandSize() { return landSize; }
        public void setLandSize(String landSize) { this.landSize = landSize; }

        public String getSoilType() { return soilType; }
        public void setSoilType(String soilType) { this.soilType = soilType; }

        public String getPreferredCrops() { return preferredCrops; }
        public void setPreferredCrops(String preferredCrops) { this.preferredCrops = preferredCrops; }
    }

    public static class FarmerPreferencesRequest {
        private Boolean lowLiteracyMode;

        @Size(max = 20, message = "Preferred language must be at most 20 characters")
        private String preferredLanguage;

        public Boolean getLowLiteracyMode() { return lowLiteracyMode; }
        public void setLowLiteracyMode(Boolean lowLiteracyMode) { this.lowLiteracyMode = lowLiteracyMode; }
        public String getPreferredLanguage() { return preferredLanguage; }
        public void setPreferredLanguage(String preferredLanguage) { this.preferredLanguage = preferredLanguage; }
    }
}