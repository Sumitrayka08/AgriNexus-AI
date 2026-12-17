package com.agrinexus.controller;

import com.agrinexus.service.AiWarmupService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiWarmupController {

    private final AiWarmupService aiWarmupService;

    public AiWarmupController(AiWarmupService aiWarmupService) {
        this.aiWarmupService = aiWarmupService;
    }

    @Operation(
            summary = "Warm up AI microservice",
            description = "Asynchronously probes the AI microservice /health endpoint with a short timeout and returns state 'ready' or 'warming'."
    )
    @PostMapping("/warmup")
    public ResponseEntity<Map<String, String>> warmup() {
        String state = aiWarmupService.triggerWarmup();
        return ResponseEntity.ok(Map.of("state", state));
    }
}
