package com.agrinexus.controller;

import com.agrinexus.config.PageableUtils;
import com.agrinexus.dto.CropImageAnalysisResponse;
import com.agrinexus.dto.PagedResponse;
import com.agrinexus.dto.ScanFeedbackRequest;
import com.agrinexus.entity.CropImageAnalysis;
import com.agrinexus.entity.Farm;
import com.agrinexus.entity.User;
import com.agrinexus.repository.FarmRepository;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.CropCatalogService;
import com.agrinexus.service.CropImageAnalysisService;
import com.agrinexus.service.LocalizationService;
import com.agrinexus.service.PdfReportService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/crop-image")
public class CropImageAnalysisController {

    static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024; // 5 MB
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/jpg", "image/png");
    private static final Set<String> ALLOWED_SORTS = Set.of("id", "createdAt", "disease", "confidence");

    private final CropImageAnalysisService cropImageAnalysisService;
    private final CropCatalogService cropCatalogService;
    private final PdfReportService pdfReportService;
    private final LocalizationService localizationService;
    private final FarmRepository farmRepository;
    private final UserRepository userRepository;
    private final String uploadDirectory = "uploads/";

    public CropImageAnalysisController(
            CropImageAnalysisService cropImageAnalysisService,
            CropCatalogService cropCatalogService,
            PdfReportService pdfReportService,
            LocalizationService localizationService,
            FarmRepository farmRepository,
            UserRepository userRepository) {
        this.cropImageAnalysisService = cropImageAnalysisService;
        this.cropCatalogService = cropCatalogService;
        this.pdfReportService = pdfReportService;
        this.localizationService = localizationService;
        this.farmRepository = farmRepository;
        this.userRepository = userRepository;
    }

    @GetMapping("/crops")
    public ResponseEntity<Map<String, Object>> getSupportedCrops() {
        List<String> crops = cropCatalogService.getSupportedCrops();
        return ResponseEntity.ok(Map.of("crops", crops, "count", crops.size()));
    }

    @PostMapping("/analyze")
    public ResponseEntity<?> analyze(Authentication authentication,
                                     @RequestParam("file") MultipartFile file,
                                     @RequestParam(value = "gradcam", defaultValue = "false") boolean gradcam,
                                     @RequestParam(value = "crop", required = false) String crop,
                                     @RequestParam(required = false) String lang,
                                     HttpServletRequest httpRequest) {
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Please upload a valid crop image file"));
        }

        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            return ResponseEntity.badRequest().body(Map.of("message", "Image file exceeds maximum allowed size of 5 MB"));
        }

        String extension = extractExtension(file.getOriginalFilename());
        if (extension == null || !ALLOWED_EXTENSIONS.contains(extension)) {
            return ResponseEntity.badRequest().body(Map.of("message", "Only .jpg, .jpeg, and .png image extensions are allowed"));
        }

        String contentType = normalizeContentType(file.getContentType());
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType)) {
            return ResponseEntity.badRequest().body(Map.of("message", "Invalid image content type. Only JPEG and PNG are supported"));
        }

        String normalizedCrop = cropCatalogService.validateAndNormalizeCrop(crop);
        User user = getCurrentUser(authentication);

        try {
            byte[] imageBytes = file.getBytes();
            if (imageBytes.length == 0 || imageBytes.length > MAX_FILE_SIZE_BYTES) {
                return ResponseEntity.badRequest().body(Map.of("message", "Image file must be non-empty and at most 5 MB"));
            }

            boolean isJpegMagic = hasJpegMagicBytes(imageBytes);
            boolean isPngMagic = hasPngMagicBytes(imageBytes);
            if (!isJpegMagic && !isPngMagic) {
                return ResponseEntity.badRequest().body(Map.of("message", "File content is not a valid JPEG or PNG image"));
            }
            if (containsPolyglotMarkup(imageBytes)) {
                return ResponseEntity.badRequest().body(Map.of("message", "Rejected suspicious polyglot payload inside uploaded image"));
            }

            boolean expectsPng = "png".equals(extension) && "image/png".equals(contentType);
            boolean expectsJpeg = ("jpg".equals(extension) || "jpeg".equals(extension))
                    && ("image/jpeg".equals(contentType) || "image/jpg".equals(contentType));

            if ((isPngMagic && !expectsPng) || (isJpegMagic && !expectsJpeg)) {
                return ResponseEntity.badRequest().body(Map.of("message", "Image file signature does not match file extension and content type"));
            }

            Path uploadPath = Paths.get(uploadDirectory);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            // Generate server-side filename only; never persist user-supplied filenames
            String normalizedExtension = isPngMagic ? ".png" : ".jpg";
            String serverFileName = UUID.randomUUID() + normalizedExtension;
            Path filePath = uploadPath.resolve(serverFileName).normalize();
            Files.write(filePath, imageBytes);

            try {
                CropImageAnalysis result = normalizedCrop != null
                        ? cropImageAnalysisService.analyzeImage(user, serverFileName, filePath, gradcam, normalizedCrop)
                        : cropImageAnalysisService.analyzeImage(user, serverFileName, filePath, gradcam);
                String resolvedLang = localizationService.resolveLang(lang, httpRequest);
                CropImageAnalysisResponse dto = cropImageAnalysisService.toResponse(result);
                return ResponseEntity.ok(localizeAnalysisResponse(dto, resolvedLang));
            } catch (RuntimeException ex) {
                Files.deleteIfExists(filePath);
                throw ex;
            }

        } catch (IOException e) {
            return ResponseEntity.internalServerError().body(Map.of("message", "Failed to process image file", "error", e.getMessage()));
        }
    }

    @PostMapping("/{id}/feedback")
    public ResponseEntity<CropImageAnalysisResponse.FeedbackSummary> submitFeedback(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody ScanFeedbackRequest request) {
        User user = getCurrentUser(authentication);
        CropImageAnalysisResponse.FeedbackSummary summary =
                cropImageAnalysisService.submitFeedback(id, user, request);
        return ResponseEntity.ok(summary);
    }

    @GetMapping("/history")
    public ResponseEntity<PagedResponse<CropImageAnalysisResponse>> history(
            Authentication authentication,
            @RequestParam(required = false) String disease,
            @RequestParam(required = false) String crop,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String lang,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort,
            HttpServletRequest httpRequest) {
        User user = getCurrentUser(authentication);
        String resolvedLang = localizationService.resolveLang(lang, httpRequest);
        Pageable pageable = PageableUtils.createPageable(page, size, sort, "createdAt", ALLOWED_SORTS);
        Page<CropImageAnalysisResponse> history = cropImageAnalysisService
                .getHistory(user, disease, crop, from, to, pageable)
                .map(cropImageAnalysisService::toResponse)
                .map(dto -> localizeAnalysisResponse(dto, resolvedLang));
        return ResponseEntity.ok(PagedResponse.from(history));
    }

    private CropImageAnalysisResponse localizeAnalysisResponse(CropImageAnalysisResponse dto, String lang) {
        if ("en".equals(lang) || dto == null) {
            return dto;
        }
        dto.setRecommendation(localizationService.localizeDiseaseRemedy(
                dto.getDisease(), dto.getRecommendation(), lang
        ));
        if (dto.getTopPredictions() != null) {
            dto.getTopPredictions().forEach(tp ->
                    tp.setRecommendation(localizationService.localizeDiseaseRemedy(
                            tp.getDisease(), tp.getRecommendation(), lang
                    ))
            );
        }
        return dto;
    }

    @GetMapping("/history/summary")
    public ResponseEntity<Map<String, Object>> historySummary(
            Authentication authentication,
            @RequestParam(required = false) String disease,
            @RequestParam(required = false) String crop,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        User user = getCurrentUser(authentication);
        return ResponseEntity.ok(cropImageAnalysisService.getHistorySummary(user, disease, crop, from, to));
    }

    @GetMapping("/{id}/report")
    public ResponseEntity<byte[]> downloadPdfReport(
            Authentication authentication,
            @PathVariable Long id) {
        User user = getCurrentUser(authentication);
        CropImageAnalysis analysis = cropImageAnalysisService.getAnalysisForUser(id, user);
        List<Farm> farms = farmRepository.findByUser(analysis.getUser());
        byte[] pdfBytes = pdfReportService.generateAnalysisReport(
                analysis,
                cropImageAnalysisService.parseTopPredictions(analysis),
                analysis.getUser(),
                farms
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(
                ContentDisposition.attachment().filename("agrinexus-analysis-" + id + ".pdf").build()
        );
        return ResponseEntity.ok().headers(headers).body(pdfBytes);
    }

    private String extractExtension(String filename) {
        if (filename == null) {
            return null;
        }
        int dotIndex = filename.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == filename.length() - 1) {
            return null;
        }
        return filename.substring(dotIndex + 1).trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeContentType(String rawContentType) {
        if (rawContentType == null) {
            return null;
        }
        int semiIndex = rawContentType.indexOf(';');
        String baseType = semiIndex >= 0 ? rawContentType.substring(0, semiIndex) : rawContentType;
        return baseType.trim().toLowerCase(Locale.ROOT);
    }

    private boolean hasJpegMagicBytes(byte[] bytes) {
        return bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF;
    }

    private boolean hasPngMagicBytes(byte[] bytes) {
        return bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47
                && bytes[4] == 0x0D
                && bytes[5] == 0x0A
                && bytes[6] == 0x1A
                && bytes[7] == 0x0A;
    }

    private boolean containsPolyglotMarkup(byte[] bytes) {
        int inspectLen = Math.min(bytes.length, 4096);
        String sample = new String(bytes, 0, inspectLen, java.nio.charset.StandardCharsets.ISO_8859_1)
                .toLowerCase(java.util.Locale.ROOT);
        return sample.contains("<script")
                || sample.contains("<html")
                || sample.contains("<!doctype")
                || sample.contains("<svg")
                || sample.contains("<?php");
    }

    private User getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalArgumentException("Unauthorized");
        }
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }
}
