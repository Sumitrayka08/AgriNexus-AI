package com.agrinexus.controller;

import com.agrinexus.dto.PhaseIDtos.*;
import com.agrinexus.entity.User;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.EquipmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/equipment")
@Tag(name = "Equipment Rental Marketplace", description = "P2P farm equipment listings, double-booking-safe bookings, ratings, and moderation reports")
public class EquipmentController {

    private final EquipmentService equipmentService;
    private final UserRepository userRepository;

    public EquipmentController(EquipmentService equipmentService, UserRepository userRepository) {
        this.equipmentService = equipmentService;
        this.userRepository = userRepository;
    }

    @GetMapping
    @Operation(summary = "Search active equipment listings by district, type, date, and Haversine distance")
    public ResponseEntity<List<EquipmentListingDto>> search(
            @RequestParam(required = false) String district,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng) {
        return ResponseEntity.ok(equipmentService.searchListings(district, type, date, lat, lng));
    }

    @GetMapping("/mine")
    @Operation(summary = "List equipment listings owned by the authenticated farmer")
    public ResponseEntity<List<EquipmentListingDto>> mine(Authentication authentication) {
        return ResponseEntity.ok(equipmentService.listMyListings(getCurrentUser(authentication)));
    }

    @PostMapping
    @Operation(summary = "Create a new farm equipment listing")
    public ResponseEntity<EquipmentListingDto> create(
            Authentication authentication,
            @Valid @RequestBody EquipmentRequest req) {
        return ResponseEntity.ok(equipmentService.createListing(getCurrentUser(authentication), req));
    }

    @PostMapping("/{id}/book")
    @Operation(summary = "Request a rental booking (server computes INR estimate)")
    public ResponseEntity<BookingDto> book(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody BookingCreateRequest req) {
        return ResponseEntity.ok(equipmentService.requestBooking(getCurrentUser(authentication), id, req));
    }

    @GetMapping("/bookings")
    @Operation(summary = "List bookings where authenticated user is owner or renter")
    public ResponseEntity<List<BookingDto>> myBookings(Authentication authentication) {
        return ResponseEntity.ok(equipmentService.getMyBookings(getCurrentUser(authentication)));
    }

    @PostMapping("/bookings/{bookingId}/respond")
    @Operation(summary = "Transition booking state (ACCEPT checks overlap under DB write lock)")
    public ResponseEntity<BookingDto> respond(
            Authentication authentication,
            @PathVariable Long bookingId,
            @Valid @RequestBody BookingRespondRequest req) {
        return ResponseEntity.ok(equipmentService.respondToBooking(getCurrentUser(authentication), bookingId, req.getAction()));
    }

    @PostMapping("/bookings/{bookingId}/rate")
    @Operation(summary = "Rate a completed rental booking (1 to 5 stars, renter-only)")
    public ResponseEntity<BookingDto> rate(
            Authentication authentication,
            @PathVariable Long bookingId,
            @Valid @RequestBody BookingRatingRequest req) {
        return ResponseEntity.ok(equipmentService.rateBooking(getCurrentUser(authentication), bookingId, req));
    }

    @PostMapping("/{id}/report")
    @Operation(summary = "Report an equipment listing for admin moderation review")
    public ResponseEntity<Map<String, Object>> report(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody ReportListingRequest req) {
        var r = equipmentService.reportListing(getCurrentUser(authentication), id, req.getReason());
        return ResponseEntity.ok(Map.of("reported", true, "reportId", r.getId(), "status", r.getStatus()));
    }

    private User getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalArgumentException("Unauthorized");
        }
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }
}
