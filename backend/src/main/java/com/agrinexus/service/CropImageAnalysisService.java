package com.agrinexus.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.agrinexus.dto.AiPredictionResponse;
import com.agrinexus.dto.CropImageAnalysisResponse;
import com.agrinexus.dto.ScanFeedbackRequest;
import com.agrinexus.entity.CropImageAnalysis;
import com.agrinexus.entity.Role;
import com.agrinexus.entity.ScanFeedback;
import com.agrinexus.entity.User;
import com.agrinexus.exception.AiServiceUnavailableException;
import com.agrinexus.repository.CropImageAnalysisRepository;
import com.agrinexus.repository.ScanFeedbackRepository;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Service
public class CropImageAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(CropImageAnalysisService.class);
    private static final int DEFAULT_RETRY_AFTER_SECONDS = 60;
    private static final int MAX_LOG_BODY_LENGTH = 300;

    private final CropImageAnalysisRepository cropImageAnalysisRepository;

    private ScanFeedbackRepository scanFeedbackRepository;

    private final RestClient restClient;

    private final String aiServiceUrl;

    private final ObjectMapper objectMapper;

    private final int maxAttempts;

    private final long retryDelayMs;

    private final long totalRetryWindowMs;

    private final Semaphore concurrencyLimiter;

    public CropImageAnalysisService(
            CropImageAnalysisRepository cropImageAnalysisRepository,
            RestClient.Builder restClientBuilder,
            @Value("${ai.service.url:https://agrinexus-ai-service-rf6v.onrender.com}") String aiServiceUrl) {
        this(cropImageAnalysisRepository, restClientBuilder, new ObjectMapper(), aiServiceUrl, 6, 8000L, 15000, 30000, 90000L, 8);
    }

    public CropImageAnalysisService(
            CropImageAnalysisRepository cropImageAnalysisRepository,
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper,
            @Value("${ai.service.url:https://agrinexus-ai-service-rf6v.onrender.com}") String aiServiceUrl) {
        this(cropImageAnalysisRepository, restClientBuilder, objectMapper, aiServiceUrl, 6, 8000L, 15000, 30000, 90000L, 8);
    }

    @Autowired
    public CropImageAnalysisService(
            CropImageAnalysisRepository cropImageAnalysisRepository,
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper,
            @Value("${ai.service.url:https://agrinexus-ai-service-rf6v.onrender.com}") String aiServiceUrl,
            @Value("${ai.service.max-attempts:6}") int maxAttempts,
            @Value("${ai.service.retry-delay-ms:8000}") long retryDelayMs,
            @Value("${ai.service.connect-timeout-ms:15000}") int connectTimeoutMs,
            @Value("${ai.service.read-timeout-ms:30000}") int readTimeoutMs,
            @Value("${ai.service.total-retry-window-ms:90000}") long totalRetryWindowMs,
            @Value("${ai.service.max-concurrent-calls:8}") int maxConcurrentCalls) {

        this.cropImageAnalysisRepository =
                cropImageAnalysisRepository;
        this.objectMapper = objectMapper;
        this.aiServiceUrl = aiServiceUrl;
        this.maxAttempts = Math.max(1, maxAttempts);
        this.retryDelayMs = Math.max(0L, retryDelayMs);
        this.totalRetryWindowMs = Math.max(100L, totalRetryWindowMs);
        this.concurrencyLimiter = new Semaphore(Math.max(1, maxConcurrentCalls));

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Math.max(100, connectTimeoutMs));
        requestFactory.setReadTimeout(Math.max(100, readTimeoutMs));

        this.restClient = restClientBuilder
                .baseUrl(aiServiceUrl)
                .requestFactory(requestFactory)
                .build();
    }

    public CropImageAnalysisService(
            CropImageAnalysisRepository cropImageAnalysisRepository,
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper,
            String aiServiceUrl,
            int maxAttempts,
            long retryDelayMs) {
        this(cropImageAnalysisRepository, restClientBuilder, objectMapper, aiServiceUrl, maxAttempts, retryDelayMs, 15000, 30000, 90000L, 8);
    }

    public CropImageAnalysisService(
            CropImageAnalysisRepository cropImageAnalysisRepository,
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper,
            String aiServiceUrl,
            int maxAttempts,
            long retryDelayMs,
            int connectTimeoutMs,
            int readTimeoutMs) {
        this(cropImageAnalysisRepository, restClientBuilder, objectMapper, aiServiceUrl, maxAttempts, retryDelayMs, connectTimeoutMs, readTimeoutMs, 90000L, 8);
    }

    @Autowired(required = false)
    public void setScanFeedbackRepository(ScanFeedbackRepository scanFeedbackRepository) {
        this.scanFeedbackRepository = scanFeedbackRepository;
    }

    public CropImageAnalysis analyzeImage(
            User user,
            String imageName,
            Path imagePath) {
        return analyzeImage(user, imageName, imagePath, false, null);
    }

    public CropImageAnalysis analyzeImage(
            User user,
            String imageName,
            Path imagePath,
            boolean includeGradcam) {
        return analyzeImage(user, imageName, imagePath, includeGradcam, null);
    }

    public CropImageAnalysis analyzeImage(
            User user,
            String imageName,
            Path imagePath,
            boolean includeGradcam,
            String selectedCrop) {

        try {

            byte[] imageBytes =
                    Files.readAllBytes(imagePath);

            final String safeFileName = (imageName != null && !imageName.trim().isEmpty())
                    ? imageName
                    : "crop_leaf.jpg";

            ByteArrayResource imageResource =
                    new ByteArrayResource(imageBytes) {

                        @Override
                        public String getFilename() {
                            return safeFileName.contains(".") ? safeFileName : safeFileName + ".jpg";
                        }
                    };

            HttpHeaders fileHeaders = new HttpHeaders();
            String detectedContentType = Files.probeContentType(imagePath);
            if (detectedContentType == null || !detectedContentType.startsWith("image/")) {
                fileHeaders.setContentType(MediaType.IMAGE_JPEG);
            } else {
                fileHeaders.setContentType(MediaType.parseMediaType(detectedContentType));
            }

            HttpEntity<ByteArrayResource> fileEntity =
                    new HttpEntity<>(imageResource, fileHeaders);

            MultiValueMap<String, Object> body =
                    new LinkedMultiValueMap<>();

            body.add("file", fileEntity);

            if (!concurrencyLimiter.tryAcquire()) {
                log.warn("AI microservice bulkhead saturated (all concurrent slots busy); failing fast with 503.");
                throw new AiServiceUnavailableException(DEFAULT_RETRY_AFTER_SECONDS, null);
            }

            AiPredictionResponse prediction = null;
            Exception lastException = null;
            long deadlineNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(totalRetryWindowMs);

            try {
                for (int attempt = 1; attempt <= maxAttempts; attempt++) {
                    if (attempt > 1 && System.nanoTime() >= deadlineNanos) {
                        log.warn("AI cold-start retry window ({}ms) exhausted after {} attempt(s).", totalRetryWindowMs, attempt - 1);
                        break;
                    }
                    try {
                        log.info("Sending prediction request to AI microservice (attempt {}/{}): {}", attempt, maxAttempts, aiServiceUrl);
                        prediction = restClient
                                .post()
                                .uri(uriBuilder -> {
                                    uriBuilder.path("/predict").queryParam("gradcam", includeGradcam);
                                    if (selectedCrop != null && !selectedCrop.isBlank()) {
                                        uriBuilder.queryParam("crop", selectedCrop.trim());
                                    }
                                    return uriBuilder.build();
                                })
                                .contentType(
                                        MediaType.MULTIPART_FORM_DATA)
                                .body(body)
                                .retrieve()
                                .body(AiPredictionResponse.class);

                        if (prediction != null) {
                            log.info("AI microservice prediction succeeded on attempt {}: disease={}, confidence={}",
                                    attempt, prediction.getDisease(), prediction.getConfidence());
                            break;
                        }
                        log.warn("AI microservice returned an empty body on attempt {}/{}", attempt, maxAttempts);
                    } catch (RestClientResponseException e) {
                        lastException = e;
                        log.warn("AI microservice returned HTTP {} on attempt {}/{}: {}",
                                e.getStatusCode().value(), attempt, maxAttempts,
                                truncateForLog(e.getResponseBodyAsString(), MAX_LOG_BODY_LENGTH));
                    } catch (ResourceAccessException e) {
                        lastException = e;
                        log.warn("AI microservice unreachable or timed out on attempt {}/{}: {}",
                                attempt, maxAttempts, truncateForLog(e.getMessage(), MAX_LOG_BODY_LENGTH));
                    } catch (Exception e) {
                        lastException = e;
                        log.warn("AI microservice error on attempt {}/{}: {}",
                                attempt, maxAttempts, truncateForLog(e.getMessage(), MAX_LOG_BODY_LENGTH));
                    }

                    long remainingMs = TimeUnit.NANOSECONDS.toMillis(deadlineNanos - System.nanoTime());
                    if (attempt < maxAttempts && retryDelayMs > 0 && remainingMs > 0) {
                        long sleepMs = Math.min(retryDelayMs, remainingMs);
                        try {
                            Thread.sleep(sleepMs);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            break;
                        }
                    }
                }
            } finally {
                concurrencyLimiter.release();
            }

            if (prediction == null) {
                log.error("AI microservice unavailable after retry window ({}ms / max {} attempts).", totalRetryWindowMs, maxAttempts);
                throw new AiServiceUnavailableException(DEFAULT_RETRY_AFTER_SECONDS, lastException);
            }

            String disease =
                    prediction.getDisease();

            Double confidence =
                    prediction.getConfidence();

            String recommendation = prediction.getRecommendation();
            if (recommendation == null || recommendation.trim().isEmpty()) {
                recommendation = generateRecommendation(disease);
            }

            CropImageAnalysis analysis =
                    new CropImageAnalysis();

            String resolvedSelectedCrop = (prediction.getSelectedCrop() != null && !prediction.getSelectedCrop().isBlank())
                    ? prediction.getSelectedCrop()
                    : (selectedCrop != null && !selectedCrop.isBlank() ? selectedCrop.trim() : null);

            analysis.setUser(user);
            analysis.setImageName(safeFileName);
            analysis.setDisease(disease);
            analysis.setConfidence(confidence);
            analysis.setRecommendation(recommendation);
            analysis.setSelectedCrop(resolvedSelectedCrop);
            analysis.setLowConfidence(Boolean.TRUE.equals(prediction.getLowConfidence())
                    || (confidence != null && confidence < 60.0));
            analysis.setHeatmapBase64(prediction.getHeatmapBase64());
            analysis.setTopPredictionsJson(serializeTopPredictions(prediction.getTopPredictions()));
            analysis.setCropFilterApplied(prediction.getCropFilterApplied());
            analysis.setCreatedAt(LocalDateTime.now());

            CropImageAnalysis saved = cropImageAnalysisRepository.save(analysis);
            saved.setCropFilterApplied(prediction.getCropFilterApplied());
            return saved;

        } catch (AiServiceUnavailableException e) {

            throw e;

        } catch (IOException e) {

            throw new RuntimeException(
                    "Failed to read uploaded image",
                    e);

        } catch (RuntimeException e) {

            throw e;

        } catch (Exception e) {

            log.warn("Unexpected error invoking AI microservice: {}", truncateForLog(e.getMessage(), MAX_LOG_BODY_LENGTH));
            throw new AiServiceUnavailableException(DEFAULT_RETRY_AFTER_SECONDS, e);
        }
    }

    private String truncateForLog(String value, int maxLen) {
        if (value == null || value.isBlank()) {
            return "<empty>";
        }
        String singleLine = value.replaceAll("[\\r\\n]+", " ").trim();
        return singleLine.length() <= maxLen ? singleLine : singleLine.substring(0, maxLen) + "...(truncated)";
    }

    private String generateRecommendation(
            String disease) {

        if (disease == null) {

            return "Unable to determine crop disease.";
        }

        if (disease.contains("healthy")) {

            return "Crop appears healthy. Continue regular irrigation, "
                    + "fertilization and pest monitoring.";
        }

        if (disease.contains("Apple_scab")) {

            return "Apple scab detected. Remove infected leaves and fruit, "
                    + "improve air circulation and consider appropriate "
                    + "fungicide treatment according to agricultural guidance.";
        }

        if (disease.contains("Black_rot")) {

            return "Black rot detected. Remove infected plant material, "
                    + "maintain field sanitation and consider appropriate "
                    + "fungicide treatment.";
        }

        if (disease.contains("Early_blight")) {

            return "Early blight detected. Remove affected leaves, "
                    + "avoid overhead irrigation and maintain proper "
                    + "plant spacing.";
        }

        if (disease.contains("Late_blight")) {

            return "Late blight detected. Remove affected plant material, "
                    + "avoid prolonged leaf wetness and seek appropriate "
                    + "disease-management treatment.";
        }

        if (disease.contains("Bacterial_spot")) {

            return "Bacterial spot detected. Remove severely affected "
                    + "plant material, avoid overhead irrigation and "
                    + "maintain good field sanitation.";
        }

        if (disease.contains("Powdery_mildew")) {

            return "Powdery mildew detected. Improve air circulation, "
                    + "avoid excessive humidity and consider an appropriate "
                    + "fungicide treatment.";
        }

        return "Disease detected. Inspect the affected crop carefully "
                + "and consult an agricultural expert for appropriate "
                + "treatment.";
    }

    public List<CropImageAnalysis> getHistory(
            User user) {

        return cropImageAnalysisRepository
                .findByUser(user);
    }

    public Page<CropImageAnalysis> getHistory(
            User user,
            Pageable pageable) {

        return cropImageAnalysisRepository
                .findByUser(user, pageable);
    }

    public Page<CropImageAnalysis> getHistory(
            User user,
            String disease,
            String crop,
            LocalDate from,
            LocalDate to,
            Pageable pageable) {

        return cropImageAnalysisRepository.findFilteredByUser(
                user,
                toLikePattern(disease),
                toLikePattern(crop),
                from != null ? from.atStartOfDay() : LocalDateTime.of(1970, 1, 1, 0, 0),
                to != null ? to.atTime(LocalTime.MAX) : LocalDateTime.of(2999, 12, 31, 23, 59, 59),
                pageable
        );
    }

    public Map<String, Object> getHistorySummary(
            User user,
            String disease,
            String crop,
            LocalDate from,
            LocalDate to) {

        List<CropImageAnalysis> rows = cropImageAnalysisRepository.findFilteredByUserOrdered(
                user,
                toLikePattern(disease),
                toLikePattern(crop),
                from != null ? from.atStartOfDay() : LocalDateTime.of(1970, 1, 1, 0, 0),
                to != null ? to.atTime(LocalTime.MAX) : LocalDateTime.of(2999, 12, 31, 23, 59, 59)
        );

        Map<String, Long> countsByDisease = new LinkedHashMap<>();
        DateTimeFormatter dateFmt = DateTimeFormatter.ISO_LOCAL_DATE;

        List<Map<String, Object>> confidenceTrend = rows.stream()
                .map(row -> {
                    String label = row.getDisease() != null ? row.getDisease().replace("_", " ") : "Unknown";
                    countsByDisease.merge(label, 1L, Long::sum);
                    Map<String, Object> point = new LinkedHashMap<>();
                    point.put("id", row.getId());
                    point.put("date", row.getCreatedAt() != null ? row.getCreatedAt().toLocalDate().format(dateFmt) : "");
                    point.put("confidence", row.getConfidence() != null ? Math.round(row.getConfidence() * 100.0) / 100.0 : 0.0);
                    point.put("disease", label);
                    return point;
                })
                .toList();

        List<Map<String, Object>> diseaseFrequency = countsByDisease.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .map(e -> Map.<String, Object>of("disease", e.getKey(), "count", e.getValue()))
                .toList();

        return Map.of(
                "totalAnalyses", rows.size(),
                "diseaseFrequency", diseaseFrequency,
                "confidenceTrend", confidenceTrend
        );
    }

    public CropImageAnalysis getAnalysisForUser(Long id, User user) {
        CropImageAnalysis analysis = cropImageAnalysisRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Analysis record not found with id: " + id));
        if (user.getRole() != Role.ADMIN && !analysis.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("You do not have permission to access this analysis report");
        }
        return analysis;
    }

    public List<AiPredictionResponse.TopPrediction> parseTopPredictions(CropImageAnalysis entity) {
        return deserializeTopPredictions(entity.getTopPredictionsJson());
    }

    private String toLikePattern(String term) {
        if (term == null || term.isBlank()) {
            return "%";
        }
        return "%" + term.trim().toLowerCase(Locale.ROOT).replace(" ", "_") + "%";
    }

    public CropImageAnalysisResponse.FeedbackSummary submitFeedback(
            Long analysisId,
            User currentUser,
            ScanFeedbackRequest request) {
        if (scanFeedbackRepository == null) {
            throw new IllegalStateException("ScanFeedbackRepository is not available");
        }
        CropImageAnalysis analysis = cropImageAnalysisRepository.findById(analysisId)
                .orElseThrow(() -> new IllegalArgumentException("Analysis record not found with id: " + analysisId));

        if (!analysis.getUser().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("Only the owner of this scan can submit feedback");
        }

        LocalDateTime now = LocalDateTime.now();
        ScanFeedback feedback = scanFeedbackRepository.findByAnalysisId(analysisId)
                .orElseGet(() -> {
                    ScanFeedback created = new ScanFeedback();
                    created.setAnalysis(analysis);
                    created.setUser(currentUser);
                    created.setCreatedAt(now);
                    return created;
                });

        boolean isCorrect = Boolean.TRUE.equals(request.getIsCorrect());
        feedback.setIsCorrect(isCorrect);
        if (isCorrect) {
            feedback.setActualDisease(null);
        } else {
            String actual = request.getActualDisease() != null ? request.getActualDisease().trim() : null;
            feedback.setActualDisease(actual != null && !actual.isEmpty() ? actual : null);
        }
        feedback.setUpdatedAt(now);

        ScanFeedback saved = scanFeedbackRepository.save(feedback);
        return new CropImageAnalysisResponse.FeedbackSummary(
                saved.getId(),
                saved.getIsCorrect(),
                saved.getActualDisease(),
                saved.getUpdatedAt()
        );
    }

    public CropImageAnalysisResponse toResponse(CropImageAnalysis entity) {
        CropImageAnalysisResponse dto = new CropImageAnalysisResponse();
        dto.setId(entity.getId());
        dto.setImageName(entity.getImageName());
        dto.setDisease(entity.getDisease());
        dto.setConfidence(entity.getConfidence());
        dto.setRecommendation(entity.getRecommendation());
        dto.setLowConfidence(Boolean.TRUE.equals(entity.getLowConfidence()));
        dto.setHeatmapBase64(entity.getHeatmapBase64());
        dto.setSelectedCrop(entity.getSelectedCrop());
        dto.setCropFilterApplied(entity.getCropFilterApplied());
        dto.setTopPredictions(deserializeTopPredictions(entity.getTopPredictionsJson()));
        dto.setCreatedAt(entity.getCreatedAt());
        if (scanFeedbackRepository != null && entity.getId() != null) {
            scanFeedbackRepository.findByAnalysisId(entity.getId()).ifPresent(fb ->
                    dto.setFeedback(new CropImageAnalysisResponse.FeedbackSummary(
                            fb.getId(),
                            fb.getIsCorrect(),
                            fb.getActualDisease(),
                            fb.getUpdatedAt()
                    ))
            );
        }
        return dto;
    }

    private String serializeTopPredictions(List<AiPredictionResponse.TopPrediction> topPredictions) {
        if (topPredictions == null || topPredictions.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(topPredictions);
        } catch (Exception e) {
            log.warn("Failed to serialize topPredictions: {}", e.getMessage());
            return null;
        }
    }

    private List<AiPredictionResponse.TopPrediction> deserializeTopPredictions(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<AiPredictionResponse.TopPrediction>>() {});
        } catch (Exception e) {
            log.warn("Failed to deserialize topPredictionsJson: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
}