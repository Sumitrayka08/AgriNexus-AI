package com.agrinexus.controller;

import com.agrinexus.dto.PhaseHDtos.MspPriceRequest;
import com.agrinexus.dto.PhaseHDtos.SchemeRequest;
import com.agrinexus.entity.MspPrice;
import com.agrinexus.entity.Scheme;
import com.agrinexus.service.SchemeAndMspService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin Schemes & MSP", description = "Admin CRUD and CSV/JSON import for verified government schemes & MSP")
public class AdminSchemesController {

    private final SchemeAndMspService schemeAndMspService;

    public AdminSchemesController(SchemeAndMspService schemeAndMspService) {
        this.schemeAndMspService = schemeAndMspService;
    }

    @GetMapping("/schemes")
    @Operation(summary = "List all scheme entries (admin, with staleness verification flag)")
    public ResponseEntity<List<Map<String, Object>>> listSchemes() {
        return ResponseEntity.ok(schemeAndMspService.listAdminSchemesWithMeta());
    }

    @PostMapping("/schemes/import-drafts")
    @Operation(summary = "Import bundled official reference schemes in unverified DRAFT state")
    public ResponseEntity<Map<String, Object>> importDrafts() {
        return ResponseEntity.ok(schemeAndMspService.importDraftsFromFile());
    }

    @PostMapping("/schemes/{id}/verify-activate")
    @Operation(summary = "Verify official source citation and activate a scheme record")
    public ResponseEntity<Scheme> verifyAndActivate(@PathVariable Long id,
                                                    @RequestBody Map<String, Object> payload) {
        boolean confirmed = Boolean.TRUE.equals(payload.get("confirmedOfficialSource"));
        String officialUrl = payload.get("officialUrl") instanceof String s ? s : null;
        String sourceNote = payload.get("sourceNote") instanceof String s ? s : null;
        return ResponseEntity.ok(schemeAndMspService.verifyAndActivateScheme(id, confirmed, officialUrl, sourceNote));
    }

    @PostMapping("/schemes")
    @Operation(summary = "Create or upsert a government scheme record")
    public ResponseEntity<Scheme> createScheme(@Valid @RequestBody SchemeRequest req) {
        return ResponseEntity.ok(schemeAndMspService.createOrUpdateScheme(null, req));
    }

    @PutMapping("/schemes/{id}")
    @Operation(summary = "Update a government scheme record")
    public ResponseEntity<Scheme> updateScheme(@PathVariable Long id, @Valid @RequestBody SchemeRequest req) {
        return ResponseEntity.ok(schemeAndMspService.createOrUpdateScheme(id, req));
    }

    @DeleteMapping("/schemes/{id}")
    @Operation(summary = "Delete a government scheme record")
    public ResponseEntity<Map<String, Object>> deleteScheme(@PathVariable Long id) {
        schemeAndMspService.deleteScheme(id);
        return ResponseEntity.ok(Map.of("deleted", true, "id", id));
    }

    @PostMapping("/schemes/import-csv")
    @Operation(summary = "Bulk import schemes from CSV payload")
    public ResponseEntity<Map<String, Object>> importCsv(@RequestBody Map<String, String> payload) {
        String csv = payload.get("csv");
        if (csv == null || csv.isBlank()) {
            throw new IllegalArgumentException("csv field is required");
        }
        return ResponseEntity.ok(schemeAndMspService.importSchemesFromCsv(csv));
    }

    @GetMapping("/msp")
    @Operation(summary = "List all MSP records (admin)")
    public ResponseEntity<List<MspPrice>> listMsp() {
        return ResponseEntity.ok(schemeAndMspService.listAllMsp());
    }

    @PostMapping("/msp")
    @Operation(summary = "Add a verified MSP price record")
    public ResponseEntity<MspPrice> addMsp(@Valid @RequestBody MspPriceRequest req) {
        return ResponseEntity.ok(schemeAndMspService.createMspPrice(req));
    }

    @DeleteMapping("/msp/{id}")
    @Operation(summary = "Delete an MSP price record")
    public ResponseEntity<Map<String, Object>> deleteMsp(@PathVariable Long id) {
        schemeAndMspService.deleteMspPrice(id);
        return ResponseEntity.ok(Map.of("deleted", true, "id", id));
    }
}
