package com.agrinexus.controller;

import com.agrinexus.config.VoiceProperties;
import com.agrinexus.dto.VoiceDtos.*;
import com.agrinexus.entity.User;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.BhashiniVoiceProvider;
import com.agrinexus.service.LocalizationService;
import com.agrinexus.service.OpenAiVoiceAdapter;
import com.agrinexus.service.VoiceIntentService;
import com.agrinexus.service.VoiceProvider;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * Voice capability discovery, multilingual intent routing, and optional Bhashini/OpenAI adapters.
 * Privacy guarantee: never logs audio bytes or spoken transcripts.
 */
@RestController
@RequestMapping("/api/voice")
@Tag(name = "Voice Assistant", description = "Multilingual En/Hi/Te voice intent router and optional server ASR/NMT/TTS proxy")
public class VoiceController {

    private static final Logger log = LoggerFactory.getLogger(VoiceController.class);

    private final VoiceIntentService voiceIntentService;
    private final VoiceProperties voiceProperties;
    private final BhashiniVoiceProvider bhashiniVoiceProvider;
    private final OpenAiVoiceAdapter openAiVoiceAdapter;
    private final LocalizationService localizationService;
    private final UserRepository userRepository;

    public VoiceController(VoiceIntentService voiceIntentService,
                           VoiceProperties voiceProperties,
                           BhashiniVoiceProvider bhashiniVoiceProvider,
                           OpenAiVoiceAdapter openAiVoiceAdapter,
                           LocalizationService localizationService,
                           UserRepository userRepository) {
        this.voiceIntentService = voiceIntentService;
        this.voiceProperties = voiceProperties;
        this.bhashiniVoiceProvider = bhashiniVoiceProvider;
        this.openAiVoiceAdapter = openAiVoiceAdapter;
        this.localizationService = localizationService;
        this.userRepository = userRepository;
    }

    @GetMapping("/capabilities")
    @Operation(summary = "Discover active voice provider capabilities without exposing credentials")
    public ResponseEntity<Map<String, Object>> getCapabilities() {
        boolean bhashiniReady = bhashiniVoiceProvider.isAvailable();
        boolean openaiReady = openAiVoiceAdapter.isAvailable();
        String activeProvider = bhashiniReady ? "bhashini" : (openaiReady ? "openai" : "browser");

        return ResponseEntity.ok(Map.of(
                "provider", activeProvider,
                "configuredProvider", voiceProperties.getProvider(),
                "browserWebSpeechDefault", true,
                "bhashiniEnabled", voiceProperties.getBhashini().isEnabled(),
                "bhashiniConfigured", bhashiniReady,
                "bhashiniNotice", "Browser Web Speech runs by default. Optional Bhashini ULCA/Dhruva proxy is off unless BHASHINI_ENABLED=true with registered Bhashini Udyat credentials.",
                "openaiEnabled", voiceProperties.getOpenai().isEnabled(),
                "supportedLanguages", List.of("en", "hi", "te"),
                "maxAudioBytes", voiceProperties.getMaxAudioBytes(),
                "privacyPolicy", "No audio clips or transcripts are stored or logged on the server."
        ));
    }

    @PostMapping("/query")
    @Operation(summary = "Route an English, Hindi, or Telugu voice/text query to farm actions or RAG advice")
    public ResponseEntity<VoiceQueryResponse> query(
            Authentication authentication,
            @Valid @RequestBody VoiceQueryRequest req,
            HttpServletRequest request) {
        User user = getCurrentUser(authentication);
        String resolvedLang = localizationService.resolveLang(req.getLang(), request);
        // Privacy rule: do NOT log req.getText()
        log.debug("Processing voice intent query for user={} lang={}", user.getId(), resolvedLang);
        return ResponseEntity.ok(voiceIntentService.handleQuery(user, req.getText(), req.getFarmId(), resolvedLang));
    }

    @PostMapping("/asr")
    @Operation(summary = "Optional server-side speech-to-text via configured provider (Bhashini disabled by default)")
    public ResponseEntity<?> asr(@Valid @RequestBody VoiceAsrRequest req, HttpServletRequest request) {
        String lang = localizationService.resolveLang(req.getLang(), request);
        byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(req.getAudioBase64());
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid base64 audio payload"));
        }
        if (decoded.length == 0 || decoded.length > voiceProperties.getMaxAudioBytes()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Audio payload must be between 1 byte and " + voiceProperties.getMaxAudioBytes() + " bytes"
            ));
        }

        VoiceProvider provider = resolveActiveServerProvider();
        if (provider == null) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                    "fallbackToBrowser", true,
                    "provider", "browser",
                    "message", "Server ASR provider is disabled (BHASHINI_ENABLED=false); use browser Web Speech."
            ));
        }

        try {
            String transcript = provider.speechToText(req.getAudioBase64(), lang);
            return ResponseEntity.ok(Map.of(
                    "transcript", transcript,
                    "lang", lang,
                    "provider", provider.getName()
            ));
        } catch (Exception ex) {
            log.warn("Voice ASR upstream error ({}): {}", provider.getName(), ex.getMessage());
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                    "fallbackToBrowser", true,
                    "provider", "browser",
                    "message", "Voice ASR service is unavailable right now; using browser Web Speech fallback."
            ));
        }
    }

    @PostMapping("/translate")
    @Operation(summary = "Optional server-side translation via Bhashini (disabled by default)")
    public ResponseEntity<?> translate(@Valid @RequestBody VoiceTranslateRequest req) {
        if (!bhashiniVoiceProvider.isAvailable()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                    "fallbackToBrowser", true,
                    "provider", "browser",
                    "message", "Bhashini translation is disabled (BHASHINI_ENABLED=false)."
            ));
        }
        try {
            String translated = bhashiniVoiceProvider.translate(req.getText(), req.getSourceLang(), req.getTargetLang());
            return ResponseEntity.ok(Map.of(
                    "translatedText", translated,
                    "sourceLang", req.getSourceLang(),
                    "targetLang", req.getTargetLang(),
                    "provider", "bhashini"
            ));
        } catch (Exception ex) {
            log.warn("Bhashini translation failed: {}", ex.getMessage());
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                    "fallbackToBrowser", true,
                    "message", "Translation service temporarily unavailable."
            ));
        }
    }

    @PostMapping("/tts")
    @Operation(summary = "Optional server-side TTS via Bhashini (browser SpeechSynthesis used by default)")
    public ResponseEntity<?> tts(@Valid @RequestBody VoiceTtsRequest req, HttpServletRequest request) {
        String lang = localizationService.resolveLang(req.getLang(), request);
        if (!bhashiniVoiceProvider.isAvailable()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                    "fallbackToBrowser", true,
                    "provider", "browser",
                    "message", "Bhashini TTS is disabled (BHASHINI_ENABLED=false); use browser speech synthesis."
            ));
        }
        try {
            String audioBase64 = bhashiniVoiceProvider.textToSpeech(req.getText(), lang, req.getGender());
            return ResponseEntity.ok(Map.of(
                    "audioBase64", audioBase64,
                    "lang", lang,
                    "provider", "bhashini"
            ));
        } catch (Exception ex) {
            log.warn("Bhashini TTS failed: {}", ex.getMessage());
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                    "fallbackToBrowser", true,
                    "message", "Server TTS unavailable; using browser speech synthesis."
            ));
        }
    }

    private VoiceProvider resolveActiveServerProvider() {
        if (bhashiniVoiceProvider.isAvailable()) {
            return bhashiniVoiceProvider;
        }
        if (openAiVoiceAdapter.isAvailable()) {
            return openAiVoiceAdapter;
        }
        return null;
    }

    private User getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalArgumentException("Unauthorized");
        }
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }
}
