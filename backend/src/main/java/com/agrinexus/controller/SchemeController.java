package com.agrinexus.controller;

import com.agrinexus.dto.PhaseHDtos.SchemeMatchDto;
import com.agrinexus.entity.MspPrice;
import com.agrinexus.entity.Scheme;
import com.agrinexus.entity.User;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.LocalizationService;
import com.agrinexus.service.SchemeAndMspService;
import com.agrinexus.service.SchemeEligibilityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@Tag(name = "Schemes & MSP", description = "Farmer scheme eligibility matching and verified MSP references")
public class SchemeController {

    private final SchemeEligibilityService eligibilityService;
    private final SchemeAndMspService schemeAndMspService;
    private final UserRepository userRepository;
    private final LocalizationService localizationService;

    public SchemeController(SchemeEligibilityService eligibilityService,
                            SchemeAndMspService schemeAndMspService,
                            UserRepository userRepository,
                            LocalizationService localizationService) {
        this.eligibilityService = eligibilityService;
        this.schemeAndMspService = schemeAndMspService;
        this.userRepository = userRepository;
        this.localizationService = localizationService;
    }

    @GetMapping("/schemes/matched")
    @Operation(summary = "Match active/listed schemes against authenticated farmer profile and crops")
    public ResponseEntity<Map<String, Object>> getMatchedSchemes(
            Authentication authentication,
            @RequestParam(required = false) String lang,
            HttpServletRequest request) {
        User user = getCurrentUser(authentication);
        String resolvedLang = localizationService.resolveLang(lang, request);
        List<SchemeMatchDto> matched = eligibilityService.getMatchedSchemesForUser(user, resolvedLang);
        return ResponseEntity.ok(Map.of(
                "schemes", matched,
                "disclaimer", "Indicative matching only. Verify official eligibility, documents, and deadlines directly on government portals before applying."
        ));
    }

    @GetMapping("/schemes")
    @Operation(summary = "List all cataloged government scheme entries")
    public ResponseEntity<List<Scheme>> listSchemes() {
        return ResponseEntity.ok(schemeAndMspService.listAllSchemes());
    }

    @GetMapping("/msp")
    @Operation(summary = "List admin-verified Minimum Support Price (MSP) records if entered")
    public ResponseEntity<List<MspPrice>> listMspPrices() {
        return ResponseEntity.ok(schemeAndMspService.listAllMsp());
    }

    private User getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalArgumentException("Unauthorized");
        }
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }
}
