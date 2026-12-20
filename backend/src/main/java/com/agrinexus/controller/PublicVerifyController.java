package com.agrinexus.controller;

import com.agrinexus.dto.PhaseHDtos.PublicVerificationDto;
import com.agrinexus.service.LossReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/public")
@Tag(name = "Public Loss Verification", description = "Rate-limited integrity verification without exposing farmer PII or photos")
public class PublicVerifyController {

    private final LossReportService lossReportService;

    public PublicVerifyController(LossReportService lossReportService) {
        this.lossReportService = lossReportService;
    }

    @GetMapping("/verify/{reportId}")
    @Operation(summary = "Verify report hash & server timestamp for a finalized loss report")
    public ResponseEntity<?> verify(@PathVariable String reportId) {
        Optional<PublicVerificationDto> found = lossReportService.verifyPublicReport(reportId);
        if (found.isEmpty()) {
            // Indistinguishable response for unknown ID, malformed ID, or draft report
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                    "verified", false,
                    "status", "NOT_FOUND",
                    "message", "No finalized report record matches that verification ID."
            ));
        }
        return ResponseEntity.ok(found.get());
    }
}
