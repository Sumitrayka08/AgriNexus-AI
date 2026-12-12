package com.agrinexus.controller;

import com.agrinexus.dto.IrrigationAdviceResponse;
import com.agrinexus.dto.IrrigationRequest;
import com.agrinexus.entity.IrrigationInformation;
import com.agrinexus.entity.User;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.IrrigationService;
import com.agrinexus.service.LocalizationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/irrigation")
public class IrrigationController {

    private final IrrigationService irrigationService;
    private final LocalizationService localizationService;
    private final UserRepository userRepository;

    public IrrigationController(IrrigationService irrigationService,
                                LocalizationService localizationService,
                                UserRepository userRepository) {
        this.irrigationService = irrigationService;
        this.localizationService = localizationService;
        this.userRepository = userRepository;
    }

    @PostMapping
    public ResponseEntity<?> saveIrrigation(Authentication authentication,
                                             @RequestParam(required = false) Long farmId,
                                             @Valid @RequestBody IrrigationRequest request) {
        User user = getCurrentUser(authentication);
        Long targetFarmId = request.resolveFarmId(farmId);
        if (targetFarmId == null) {
            throw new IllegalArgumentException("farmId parameter or farm object with id is required");
        }

        IrrigationInformation saved = irrigationService.saveIrrigation(user, targetFarmId, toEntity(request));
        return ResponseEntity.ok(saved);
    }

    @GetMapping("/farm/{farmId}")
    public ResponseEntity<?> getIrrigationByFarm(Authentication authentication, @PathVariable Long farmId) {
        User user = getCurrentUser(authentication);
        List<IrrigationInformation> list = irrigationService.getIrrigationByFarm(farmId, user);
        return ResponseEntity.ok(list);
    }

    @GetMapping("/advice")
    public ResponseEntity<?> getIrrigationAdvice(
            Authentication authentication,
            @RequestParam Long farmId,
            @RequestParam(required = false) String lang,
            HttpServletRequest httpRequest) {
        User user = getCurrentUser(authentication);
        IrrigationAdviceResponse advice = irrigationService.getIrrigationAdvice(farmId, user);
        String resolvedLang = localizationService.resolveLang(lang, httpRequest);
        return ResponseEntity.ok(localizationService.localizeIrrigationAdvice(advice, resolvedLang));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateIrrigation(Authentication authentication,
                                               @PathVariable Long id,
                                               @Valid @RequestBody IrrigationRequest request) {
        User user = getCurrentUser(authentication);
        IrrigationInformation updated = irrigationService.updateIrrigation(id, user, toEntity(request));
        return ResponseEntity.ok(updated);
    }

    private IrrigationInformation toEntity(IrrigationRequest request) {
        IrrigationInformation info = new IrrigationInformation();
        info.setIrrigationType(request.getIrrigationType());
        info.setFrequency(request.getFrequency());
        info.setWaterSource(request.getWaterSource());
        info.setLastIrrigationDate(request.getLastIrrigationDate());
        info.setNextIrrigationDate(request.getNextIrrigationDate());
        info.setNotes(request.getNotes());
        return info;
    }

    private User getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalArgumentException("Unauthorized");
        }
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }
}

