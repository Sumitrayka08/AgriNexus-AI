package com.agrinexus.controller;

import com.agrinexus.config.PageableUtils;
import com.agrinexus.dto.ExpertQueryRequest;
import com.agrinexus.dto.ExpertQueryResponseRequest;
import com.agrinexus.dto.PagedResponse;
import com.agrinexus.dto.QueryStatusRequest;
import com.agrinexus.entity.ExpertQuery;
import com.agrinexus.entity.User;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.ExpertQueryService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequestMapping("/api/expert/queries")
public class ExpertQueryController {

    private static final Set<String> ALLOWED_SORTS = Set.of("id", "createdAt", "updatedAt", "status");

    private final ExpertQueryService expertQueryService;
    private final UserRepository userRepository;

    public ExpertQueryController(ExpertQueryService expertQueryService, UserRepository userRepository) {
        this.expertQueryService = expertQueryService;
        this.userRepository = userRepository;
    }

    @PostMapping
    public ResponseEntity<?> createQuery(Authentication authentication, @Valid @RequestBody ExpertQueryRequest request) {
        User farmer = getCurrentUser(authentication);
        ExpertQuery query = expertQueryService.createQuery(farmer, request.getQuestion());
        return ResponseEntity.ok(query);
    }

    @GetMapping("/my")
    public ResponseEntity<PagedResponse<ExpertQuery>> getMyQueries(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        User farmer = getCurrentUser(authentication);
        Pageable pageable = PageableUtils.createPageable(page, size, sort, "createdAt", ALLOWED_SORTS);
        Page<ExpertQuery> queries = expertQueryService.getFarmerQueries(farmer, pageable);
        return ResponseEntity.ok(PagedResponse.from(queries));
    }

    @GetMapping("/available")
    public ResponseEntity<PagedResponse<ExpertQuery>> getAvailableQueries(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        Pageable pageable = PageableUtils.createPageable(page, size, sort, "createdAt", ALLOWED_SORTS);
        return ResponseEntity.ok(PagedResponse.from(expertQueryService.getAvailableQueries(pageable)));
    }

    @GetMapping
    public ResponseEntity<PagedResponse<ExpertQuery>> getAllQueries(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        Pageable pageable = PageableUtils.createPageable(page, size, sort, "createdAt", ALLOWED_SORTS);
        return ResponseEntity.ok(PagedResponse.from(expertQueryService.getAllQueries(pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ExpertQuery> getQueryById(Authentication authentication, @PathVariable Long id) {
        User currentUser = getCurrentUser(authentication);
        return ResponseEntity.ok(expertQueryService.getQueryByIdForUser(id, currentUser));
    }

    @PutMapping("/{id}/respond")
    public ResponseEntity<?> respondToQuery(Authentication authentication,
                                             @PathVariable Long id,
                                             @Valid @RequestBody ExpertQueryResponseRequest request) {
        User expert = getCurrentUser(authentication);
        ExpertQuery updated = expertQueryService.respondToQuery(id, expert, request.getResponse());
        return ResponseEntity.ok(updated);
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(@PathVariable Long id, @Valid @RequestBody QueryStatusRequest request) {
        ExpertQuery updated = expertQueryService.updateStatus(id, request.getStatus());
        return ResponseEntity.ok(updated);
    }

    private User getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalArgumentException("Unauthorized");
        }
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }
}